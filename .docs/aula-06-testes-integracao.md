# Aula 06 — Testes de Integração em APIs Spring Boot (`@SpringBootTest` e Banco H2)

> **Módulo:** Testes Automatizados  
> **Objetivo da aula:** Compreender o papel dos **Testes de Integração** na Pirâmide de Testes, entender por que testes unitários com Mocks não substituem a validação da integração entre camadas reais, e implementar testes de integração ponta a ponta em uma API **Spring Boot** utilizando **`@SpringBootTest`**, **`@AutoConfigureMockMvc`** e banco de dados em memória (**H2**).

---

## 1. Estudo de Caso: Como fazer testes de integração de uma API Spring Boot?

### O Paradoxo: "Todos os testes unitários passaram, mas a produção caiu!"

Nas Aulas 02 e 03, testamos o nosso E-Commerce dividindo-o em partes isoladas:
* Na **Aula 02**, testamos o `ProdutoService` e o `PedidoService` usando `@Mock` para fingir que o `ProdutoRepository` salvava no banco.
* Na **Aula 03**, testamos o `ProdutoController` e o `PedidoController` usando `@WebMvcTest` e `@MockitoBean` para fingir que o `Service` executava a regra.

Mas reflita: **se o `Mock` sempre responde exatamente o que mandamos no `when(...).thenReturn(...)`, quais problemas reais passam despercebidos pelos testes unitários?**

1. **Mapeamento JPA / Banco de Dados quebrado:** E se esquecermos uma anotação `@Entity`, um construtor padrão vazio exigido pelo Hibernate, ou um relacionamento `@ManyToOne` entre `Pedido` e `Produto` estiver mal configurado? O `@Mock` do repositório nunca reclama disso — mas o Hibernate falha na hora em que tentamos gravar no banco real!
2. **Consultas Customizadas do Spring Data JPA:** E se criarmos um método `findBySku(...)` ou uma `@Query` com erro de sintaxe? Só descobriremos quando o Spring Data tentar executar o SQL de verdade.
3. **Efeito Ponta a Ponta entre Camadas:** Quando o cliente envia um `POST /pedidos` comprando 3 unidades de um produto que tinha 10 no estoque, será que a requisição HTTP realmente atravessa o `PedidoController`, chama o `PedidoService`, grava o `Pedido` na tabela `pedidos` **e** atualiza a coluna `quantidade_estoque` para `7` na tabela `produtos`?

> [!IMPORTANT]
> **O Papel do Teste de Integração:** Enquanto o teste unitário verifica se cada peça funciona sozinha em isolamento, o **Teste de Integração** verifica se **as peças reais se encaixam e conversam corretamente** (`Controller → Service → Repository → Banco de Dados`).

---

## 2. Anatomia de um Teste de Integração no Spring Boot

No teste de integração da nossa API REST, subimos o contexto completo do Spring Boot com **`@SpringBootTest`**, conectamos o **`MockMvc`** com **`@AutoConfigureMockMvc`** e utilizamos um banco de dados relacional em memória (**H2**) configurado em [`src/test/resources/application.properties`](../src/test/resources/application.properties):

```mermaid
flowchart LR
    subgraph Contexto["Contexto Real do Spring Boot (@SpringBootTest)"]
        M["MockMvc<br/>(@AutoConfigureMockMvc)"] -- "1. HTTP POST /pedidos" --> C["PedidoController<br/>(Real)"]
        C -- "2. Chama" --> S["PedidoService<br/>(Real)"]
        S -- "3. SQL INSERT / UPDATE" --> R["Repositories JPA<br/>(Reais)"]
        R -- "4. Persiste" --> DB[("Banco H2<br/>(Em Memória)")]
    end
```

### Comparando as Anotações: Unitário vs. Fatia Web vs. Integração

| Característica | `@ExtendWith(MockitoExtension.class)` | `@WebMvcTest(Controller.class)` | `@SpringBootTest` + `@AutoConfigureMockMvc` |
| :--- | :--- | :--- | :--- |
| **Camadas Reais** | Apenas o `@Service` testado | Apenas o `@RestController` + Jackson | **Todas** (`Controller` + `Service` + `Repository` + `H2`) |
| **Banco de Dados** | ❌ Mockado (`@Mock`) | ❌ Não existe | ✅ **Real (H2 em memória)** |
| **O que verificamos no Assert?** | Retorno do método Java e `verify(mock)` | Status HTTP e JSON retornado pelo Mock | Status HTTP + JSON **+ Estado real gravado no banco H2** |

---

### Exemplo Prático: Testando a Integração Completa de `Produto`

Veja em [`ProdutoIntegrationTest`](../src/test/java/com/ada/demo/aula06/ProdutoIntegrationTest.java) como testamos o fluxo completo sem nenhum Mock entre o Controller, o Service e o Banco H2:

```java
@SpringBootTest
@AutoConfigureMockMvc
class ProdutoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProdutoRepository produtoRepository;

    @BeforeEach
    void limparBancoDeDados() {
        // Essencial: limpa a tabela no H2 antes de cada teste para que um teste não interfira no outro!
        produtoRepository.deleteAll();
    }

    @Test
    @DisplayName("Deve cadastrar produto via POST /produtos e persistir o registro de verdade no banco H2")
    void deveCadastrarProdutoEPersistirNoBancoH2() throws Exception {
        // 1. Arrange
        Produto novoProduto = new Produto(null, "Monitor Ultrawide", "MON-UW-34", 2800.0, 15, true);

        // 2. Act (Atravessa Controller -> Service -> Repository -> H2)
        mockMvc.perform(post("/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(novoProduto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.sku").value("MON-UW-34"));

        // 3. Assert Direto no Banco H2 (Consultamos o repositório real para provar que foi gravado!)
        Optional<Produto> salvoNoBanco = produtoRepository.findBySku("MON-UW-34");
        assertTrue(salvoNoBanco.isPresent());
        assertEquals(15, salvoNoBanco.get().getQuantidadeEstoque());
    }
}
```

---

## 3. Boas Práticas em Testes de Integração

### 1. Isolamento de Dados entre Testes (`@BeforeEach` e `deleteAll()`)
Diferente dos Mocks (que são recriados do zero a cada teste), o banco de dados **H2 em memória permanece vivo durante toda a execução da classe de teste**.
* Se o **Teste 1** fizer um `POST /produtos` com o SKU `"NOTE-01"` e você **não** limpar o banco antes do **Teste 2**, o Teste 2 encontrará `"NOTE-01"` já gravado na tabela!
* Sempre limpe as tabelas no `@BeforeEach` (respeitando a ordem das chaves estrangeiras: primeiro `pedidoRepository.deleteAll()`, depois `produtoRepository.deleteAll()`).

### 2. Quando ainda usamos `@MockitoBean` em um Teste de Integração?
Em um teste de integração da nossa API, queremos que o **nosso código e o nosso banco de dados sejam reais**. Porém, se o `PedidoService` chama um **serviço externo fora da nossa infraestrutura** (como um servidor de e-mail SMTP, gateway de pagamento da Stripe ou API dos Correios), é boa prática manter o banco H2 real e usar `@MockitoBean` **apenas para a fronteira externa** (como o `NotificacaoService` em [`PedidoIntegrationTest`](../src/test/java/com/ada/demo/aula06/PedidoIntegrationTest.java)).

---

## 4. Pesquisa Individual Guiada (20 minutos)

Consulte a documentação oficial do **[Spring Boot Reference — Testing Spring Boot Applications](https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html)** e o guia **[Baeldung — Integration Testing in Spring](https://www.baeldung.com/spring-boot-testing)** e responda às 4 questões abaixo:

1. **Modos de `webEnvironment` no `@SpringBootTest`:** Por padrão, `@SpringBootTest` usa `WebEnvironment.MOCK` (que funciona junto com `@AutoConfigureMockMvc`). Qual é a diferença entre `WebEnvironment.MOCK` e `WebEnvironment.RANDOM_PORT`?
2. **Limpando o banco com `@Transactional` vs. `deleteAll()`:** Se você anotar um método de teste de integração com `@Transactional`, o que o Spring Test faz automaticamente com a transação do banco de dados quando o método `@Test` termina? Em qual situação o uso de `@Transactional` no teste pode mascarar erros de *LazyInitializationException* ou transações reais?
3. **Anotação `@DataJpaTest`:** Na Aula 03 conhecemos a fatia `@WebMvcTest` (focada em Controllers). Para que serve a fatia **`@DataJpaTest`** no Spring Boot e quais componentes ela carrega?
4. **H2 em memória vs. Testcontainers:** O banco H2 em memória é excelente pela velocidade e simplicidade (zero configuração externa). Porém, em projetos que usam recursos específicos do PostgreSQL ou Oracle (como funções nativas ou JSONB), por que muitas equipes utilizam a biblioteca **Testcontainers** (com Docker) nos testes de integração?

---

## 5. Exercícios Práticos de Fixação

Agora é a sua vez! Vamos testar a integração ponta a ponta do fluxo de **Pedidos** (`PedidoController → PedidoService → PedidoRepository & ProdutoRepository → Banco H2`).

Abra (ou crie) [`PedidoIntegrationTest.java`](../src/test/java/com/ada/demo/aula06/PedidoIntegrationTest.java) utilizando `@SpringBootTest` e `@AutoConfigureMockMvc`:
* Injete (`@Autowired`) o `MockMvc`, `ObjectMapper`, `ProdutoRepository` e `PedidoRepository` reais.
* Utilize `@MockitoBean` apenas para o `NotificacaoService` (para podermos verificar o disparo da notificação sem depender de servidor de e-mail externo).
* No `@BeforeEach`, limpe `pedidoRepository.deleteAll()` e `produtoRepository.deleteAll()`.

### Exercício 1 — Fluxo Completo de Criação de Pedido e Baixa de Estoque no H2
Implemente o teste `deveCriarPedidoCompletoEPersistirBaixaDeEstoqueNoH2`:
1. **Arrange (No Banco Real):** Salve diretamente no `produtoRepository` um `Produto` ativo com `preco = 1500.0` e `quantidadeEstoque = 10`.
2. **Act (Via HTTP):** Envie um `POST /pedidos` com `CriarPedidoRequest("cliente@ada.tech", produtoSalvo.getId(), 3)`.
3. **Assert (HTTP + Banco H2):**
   * Verifique se o status HTTP é **`201 Created`**, `$.valorTotal = 4500.0` e `$.status = "CONFIRMADO"`.
   * Verifique no banco H2 se `pedidoRepository.count()` é igual a `1`.
   * Busque o produto novamente no `produtoRepository.findById(...)` e comprove que o `quantidadeEstoque` gravado no banco caiu de **`10` para `7`**!
   * Verifique com `verify(notificacaoService)` se a notificação de confirmação foi enviada.

### Exercício 2 — Integridade do Banco em Caso de Falha de Negócio (`422`)
Implemente o teste `naoDevePersistirPedidoNemAlterarEstoqueQuandoSaldoInsuficiente`:
1. Salve no `produtoRepository` um `Produto` com apenas **`2` unidades** em estoque.
2. Envie um `POST /pedidos` tentando comprar **`5` unidades** desse produto.
3. Verifique que a API retorna **HTTP `422 Unprocessable Entity`**.
4. Consulte o banco H2 e comprove que **nenhum pedido foi gravado** (`pedidoRepository.count() == 0`) e que o estoque do produto no banco **permaneceu intacto em `2` unidades**.

### Exercício 3 (Desafio Extra) — Fluxo Completo de Cancelamento e Estorno no H2
Implemente o teste `deveCancelarPedidoEDevolverEstoqueNoBancoH2`:
1. Salve no banco H2 um `Produto` com estoque atual `7` e um `Pedido` com status `StatusPedido.CONFIRMADO` e quantidade `3` vinculado a esse produto.
2. Envie uma requisição HTTP **`PATCH /pedidos/{id}/cancelamento`**.
3. Verifique se a resposta HTTP é **`200 OK`** com `$.status = "CANCELADO"`.
4. Consulte o `pedidoRepository` e o `produtoRepository` no banco H2 e comprove que:
   * O status do pedido no banco mudou para `StatusPedido.CANCELADO`.
   * O estoque do produto no banco voltou para **`10` unidades** (`7 + 3` estornadas)!
