# Aula 06 — Testes de Integração em APIs Spring Boot (`@SpringBootTest` e H2)

**Prof. Wenceslau Neto · Ada Tech · Testes Automatizados (BE-JV-011)**

---

## Slide 1 — 1. O Problema: "Os Mocks Passaram, Mas o Sistema Quebrou ao Juntar Tudo!"

> 🎬 **Imagine o cenário:** O `ProdutoServiceTest` (Aula 02, com `@Mock`) está 100% verde. O `ProdutoControllerTest` (Aula 03, com `@WebMvcTest` e `@MockitoBean`) também está 100% verde! Você sobe a aplicação de verdade e faz um `POST /api/produtos`. Resultado: **`500 Internal Server Error — DataIntegrityViolationException / LazyInitializationException`**!

### Por que dois componentes 100% testados com Mocks podem falhar quando trabalham juntos?

```text
Aula 02 (Service Test):    [ProdutoService Real]  ---> [ProdutoRepository MOCK]  (Não testou o SQL/JPA!)
Aula 03 (Controller Test): [ProdutoController Real] -> [ProdutoService MOCK]     (Não testou o Service real!)
---------------------------------------------------------------------------------------------------------
Aula 06 (Integração Real): [MockMvc HTTP] -> [Controller Real] -> [Service Real] -> [Repository Real] -> [Banco H2 Real]
```

### O que só o Teste de Integração consegue pegar?
1. **Mapeamento JPA / Hibernate incorreto:** Faltou `@Id`, `@GeneratedValue`, `@Column(unique = true)` ou construtor padrão na `@Entity`.
2. **Consultas Spring Data JPA inválidas:** Um método `findBySku(...)` ou `@Query` com nome de propriedade errado.
3. **Injeção de Dependências quebrada:** Faltou `@Service` ou `@Component` em uma implementação (ex.: `ConsoleNotificacaoService`).
4. **Transações e Constraints de Banco:** Violação de chave única, *rollback* em falha ou *commit* real no banco.

---

## Slide 2 — 1. Anatomia do Teste de Integração no Spring Boot (`@SpringBootTest`)

No Teste de Integração, subimos o **ApplicationContext completo do Spring Boot** com o banco de dados em memória **H2**!

```mermaid
sequenceDiagram
    autonumber
    participant T as ProdutoIntegrationTest (@SpringBootTest)
    participant C as ProdutoController (Bean Real)
    participant S as ProdutoService (Bean Real)
    participant R as ProdutoRepository (Spring Data JPA Real)
    participant DB as Banco H2 em Memória (Tabelas SQL Reais)

    T->>DB: @BeforeEach: deleteAll() / popula dados iniciais reais
    T->>C: POST /api/produtos (JSON via MockMvc)
    C->>S: cadastrarProduto(produto)
    S->>R: existsBySku("MON-4K") & save(produto)
    R->>DB: INSERT INTO produtos (nome, sku, preco, estoque) VALUES (...)
    DB-->>R: Retorna ID gerado pela sequence (id = 1)
    C-->>T: HTTP 201 Created + JSON {"id": 1, "sku": "MON-4K"}
    T->>DB: Confere direto no banco: assertTrue(repository.findBySku("MON-4K").isPresent())
```

---

## Slide 3 — 2. As 3 Anotações-Chave do Nosso Teste de Integração (`aula06`)

```java
@SpringBootTest           // 1. Sobe o contexto completo do Spring Boot (Controllers + Services + JPA + H2)
@AutoConfigureMockMvc     // 2. Injeta o MockMvc conectado a todos os Beans reais (Zero Mocks!)
@Transactional            // 3. Faz ROLLBACK automático no banco H2 ao final de cada @Test!
class ProdutoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProdutoRepository produtoRepository; // Repositório JPA REAL (não é @Mock nem @MockitoBean!)
}
```

> 💡 **Por que `@Transactional` no Teste de Integração é tão poderoso?**
>
> Quando anotamos a classe de teste com `@Transactional`, o Spring abre uma transação antes do `@Test` e executa um **`ROLLBACK` automático** assim que o teste termina! Assim, um teste que insere 10 produtos no H2 **não suja o banco** para o próximo teste!

---

## Slide 4 — 2. Isolando Configurações de Produção vs. Teste (`src/test/resources`)

Como garantir que o teste use o banco **H2 em memória** sem correr o risco de apagar o banco PostgreSQL/Oracle de produção ou homologação?

| Arquivo | Onde fica? | Quando o Spring Boot usa? |
| :--- | :--- | :--- |
| `application.properties` | `src/main/resources/` | Quando a aplicação roda normalmente (`mvn spring-boot:run` / Produção) |
| **`application.properties`** | **`src/test/resources/`** | **Sobrescreve automaticamente as propriedades durante o `mvn test`!** |

### Nosso `src/test/resources/application.properties`:

```properties
# Banco H2 em memória exclusivo para a suíte de testes
spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE
spring.datasource.driverClassName=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=

# Recria o schema das entidades JPA automaticamente ao subir o teste
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.show-sql=false
```

---

## Slide 5 — 3. A Dupla Verificação do Teste de Integração: HTTP + Estado no Banco!

Diferente da Aula 03 (onde só olhávamos a resposta JSON do `MockMvc`), no Teste de Integração fazemos **dupla verificação**:
1. **Conferimos a resposta HTTP (`201 Created` / JSON)**;
2. **Consultamos o `Repository` real para provar que o registro realmente foi gravado (ou atualizado) na tabela do banco H2!**

```java
@Test
@DisplayName("Deve cadastrar produto via POST /api/produtos e persistir registro real no banco H2")
void deveCadastrarProdutoEPersistirNoBancoH2() throws Exception {
    String novoProdutoJson = """
            {
                "nome": "Monitor 4K 27",
                "sku": "MON-4K",
                "preco": 2200.0,
                "estoque": 15
            }
            """;

    // 1. Verifica a camada HTTP (Controller + Jackson)
    mockMvc.perform(post("/api/produtos")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(novoProdutoJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.sku").value("MON-4K"));

    // 2. Verifica a camada de Persistência (Service + Repository + Banco H2)!
    Produto salvoNoBanco = produtoRepository.findBySku("MON-4K").orElseThrow();
    assertEquals("Monitor 4K 27", salvoNoBanco.getNome());
    assertEquals(15, salvoNoBanco.getEstoque());
}
```

---

## Slide 6 — 4. Quadro Comparativo Completo: Unitário vs. Fatia Web vs. Integração

| Critério | Teste Unitário (Aula 02) | Teste de Fatia Web (Aula 03) | Teste de Integração (Aula 06) |
| :--- | :--- | :--- | :--- |
| **Anotação Principal** | `@ExtendWith(MockitoExtension.class)` | `@WebMvcTest(Controller.class)` | **`@SpringBootTest` + `@AutoConfigureMockMvc`** |
| **Velocidade Média** | Ultra-rápido (`~5ms` a `20ms`) | Rápido (`~200ms` a `500ms`) | Moderado (`~1s` a `3s` na subida) |
| **Service e Repository** | Service Real + Repository `@Mock` | Service `@MockitoBean` (Sem Repository) | **Ambos 100% Reais!** |
| **Banco de Dados** | Nenhum | Nenhum | **Banco H2 em Memória (ou Testcontainers)** |
| **Objetivo Principal** | Validar todas as ramificações de regra de negócio | Validar rotas, status HTTP, JSON e `@RestControllerAdvice` | **Garantir que todas as camadas funcionam integradas de ponta a ponta** |

---

## Slide 7 — 5. Visão de Produção: H2 em Memória vs. Testcontainers (Docker)

> 🏗️ **Pergunta de Arquitetura Sênior:**
> *"O banco H2 em memória é ótimo e muito rápido, mas e se minha query usar um recurso específico do PostgreSQL (como `JSONB` ou `ILIKE`) que o H2 não suporta?"*

- **Banco H2 em Memória (`aula06`):**
  - ✅ **Vantagens:** Zero dependência de Docker instalado, sobe em 1 segundo, perfeito para entidades JPA padrão e aulas/ambientes leves.
  - ⚠️ **Limitação:** Pequenas diferenças de dialeto SQL em relação ao PostgreSQL/Oracle.
- **Testcontainers (Docker nos Testes de Integração):**
  - Sobe um container Docker real (`postgres:16-alpine`) automaticamente antes do `@SpringBootTest` e o destrói ao final.
  - É o padrão ouro atual na indústria quando o projeto usa SQL nativo avançado ou migrations Flyway/Liquibase específicas de um SGBD!

---

## Slide 8 — 6. Dinâmica da Aula 06: Pesquisa Guiada + Mão na Massa

### 🔎 Parte 2 — Pesquisa Individual Guiada (4 Questões)
1. **`@SpringBootTest` vs `@WebMvcTest`:** Qual a diferença de escopo do ApplicationContext carregado por cada anotação e como o *Context Caching* do Spring Test evita subir o contexto do zero a cada classe?
2. **Modos de `webEnvironment`:** Qual a diferença entre `MOCK` (com `@AutoConfigureMockMvc`) e `RANDOM_PORT`?
3. **Isolamento de Banco (`@Transactional` vs `deleteAll()`):** Como garantir que os dados inseridos no H2 por um teste não afetem o próximo teste?
4. **H2 vs Testcontainers:** Quais são os trade-offs entre usar H2 em memória e containers Docker efêmeros com Testcontainers?

### 🛠️ Parte 3 — Exercício Prático: `PedidoIntegrationTest` (`com.ada.demo.aula06`)
- Testar a jornada integrada completa de pedidos (`/api/pedidos` → `PedidoController` → `PedidoService` → `ProdutoService` → `PedidoRepository` + `ProdutoRepository` → Banco H2):
  1. Cadastrar um produto real no H2, fazer `POST /api/pedidos` comprando 3 unidades e **comprovar no banco H2** que o pedido foi salvo como `CONFIRMADO` **e** que o estoque do produto diminuiu de `10` para `7`!
  2. Tentar comprar quantidade maior que o estoque do H2 → validar retorno HTTP `422 Unprocessable Entity` e provar no banco que o estoque permaneceu intacto (`10`) e nenhum pedido foi gravado;
  3. Fazer `PATCH /api/pedidos/{id}/cancelar` e provar no banco H2 que o pedido mudou para `CANCELADO` e as 3 unidades voltaram para o estoque do produto (`10`)!
