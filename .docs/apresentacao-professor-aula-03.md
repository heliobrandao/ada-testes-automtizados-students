# Aula 03 — Testes na Camada de Controle com `@WebMvcTest` e `MockMvc`

**Prof. Wenceslau Neto · Ada Tech · Testes Automatizados (BE-JV-011)**

---

## Slide 1 — 1. O Problema: "Chamar `controller.criar(...)` com `new` Não Testa a Camada HTTP!"

> 🎬 **Imagine o cenário:** O `ProdutoService` está 100% testado (Aula 02). Agora você cria o `ProdutoController` e escreve um teste fazendo `new ProdutoController(service).buscarPorSku("NOTE-01")`. O teste passa! Mas quando o Frontend Angular faz `GET /api/produtos/NOTE-01`, recebe **404 Not Found** porque alguém escreveu `@GetMapping("/produto/{id}")` errado!

### O que um teste de Java puro (`new ProdutoController(...)`) NÃO enxerga?

| O que faz parte do Contrato HTTP da API REST | Testado com `new Controller()`? | Testado com `@WebMvcTest` + `MockMvc`? |
| :--- | :---: | :---: |
| **1. Rotas e Verbos HTTP (`@GetMapping`, `@PostMapping`, `@PatchMapping`)** | ❌ Não | ✅ **Sim!** |
| **2. Serialização e Deserialização JSON (Jackson `@RequestBody` / Resposta)** | ❌ Não | ✅ **Sim!** |
| **3. Códigos de Status HTTP (`200 OK`, `201 Created`, `404`, `422`)** | ❌ Parcial | ✅ **Sim!** |
| **4.Cabeçalhos HTTP (`Content-Type`, `Location` no `201 Created`)** | ❌ Não | ✅ **Sim!** |
| **5. Tratamento Global de Exceções (`@RestControllerAdvice`)** | ❌ Não | ✅ **Sim!** |

---

## Slide 2 — 1. O Conceito de *Test Slices* (Fatias de Teste) no Spring Boot

Subir a aplicação inteira (`@SpringBootTest` com Hibernate, Banco H2 e todos os Services) só para testar uma rota JSON seria lento demais. Por isso, o Spring Boot oferece os **Test Slices**:

```mermaid
flowchart LR
    subgraph SLICE["🍕 Fatia Web (@WebMvcTest) — Rápida e Focada no HTTP"]
        M["MockMvc<br/>(Simula Requisição HTTP)"] --> D["DispatcherServlet + Jackson<br/>+ @RestControllerAdvice"]
        D --> C["ProdutoController<br/>(Bean Real na Fatia)"]
    end

    C -->|"Chama Service"| S["🎭 ProdutoService<br/>(@MockitoBean / @MockBean)"]
    
    subgraph FORA["🚫 NÃO SOBE no @WebMvcTest"]
        R["ProdutoRepository / JPA / Banco H2"]
    end
```

### O que o `@WebMvcTest(ProdutoController.class)` carrega?
- **Carrega APENAS a camada Web:** `ProdutoController`, `GlobalExceptionHandler` (`@RestControllerAdvice`), conversores JSON (Jackson) e o `MockMvc`.
- **NÃO carrega `@Service` nem `@Repository`:** Nós injetamos um dublê do Service no contexto usando **`@MockitoBean`** (novo padrão do Spring Boot 3.4+, sucessor do clássico `@MockBean`).

---

## Slide 3 — 2. Anatomia de um Teste com `MockMvc` e `JsonPath`

Veja como simulamos um `GET /api/produtos/NOTE-01` completo sem abrir porta de rede:

```java
@WebMvcTest(ProdutoController.class)
class ProdutoControllerTest {

    @Autowired
    private MockMvc mockMvc; // Motor que simula requisições HTTP no DispatcherServlet

    @MockitoBean // (No Spring Boot <= 3.3 era @MockBean)
    private ProdutoService produtoService;

    @Test
    @DisplayName("GET /api/produtos/{sku} deve retornar 200 OK e o JSON do produto")
    void deveRetornar200EJsonDoProduto() throws Exception {
        // 1. ARRANGE — Programamos o Service mockado
        Produto notebook = new Produto(1L, "Notebook Pro", "NOTE-01", 4500.0, 10);
        when(produtoService.buscarPorSku("NOTE-01")).thenReturn(notebook);

        // 2. ACT & 3. ASSERT — Disparamos o GET e inspecionamos o HTTP e o JSON!
        mockMvc.perform(get("/api/produtos/NOTE-01")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nome").value("Notebook Pro"))
                .andExpect(jsonPath("$.sku").value("NOTE-01"))
                .andExpect(jsonPath("$.preco").value(4500.0));
    }
}
```

---

## Slide 4 — 2. Testando `POST` com `@RequestBody`, `201 Created` e Header `Location`

Boas práticas REST exigem que um `POST` de criação retorne **`201 Created`** e o cabeçalho **`Location`** apontando para a URI do novo recurso (`/api/produtos/MOU-01`):

```java
@Test
@DisplayName("POST /api/produtos deve retornar 201 Created, Header Location e JSON")
void deveCadastrarProdutoERetornar201() throws Exception {
    // 1. Arrange
    Produto salvo = new Produto(10L, "Mouse Sem Fio", "MOU-01", 150.0, 20);
    when(produtoService.cadastrarProduto(any(Produto.class))).thenReturn(salvo);

    String jsonBody = """
            {
                "nome": "Mouse Sem Fio",
                "sku": "MOU-01",
                "preco": 150.0,
                "estoque": 20
            }
            """;

    // 2. Act & 3. Assert
    mockMvc.perform(post("/api/produtos")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(jsonBody))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", "/api/produtos/MOU-01"))
            .andExpect(jsonPath("$.id").value(10))
            .andExpect(jsonPath("$.sku").value("MOU-01"));
}
```

---

## Slide 5 — 3. Tratamento Global de Erros (`@RestControllerAdvice`)

> 🚨 **O que deve acontecer quando o `ProdutoService` lança `RecursoNaoEncontradoException` ou `RegraNegocioException`?**
> A API nunca deve vazar um *Stack Trace* (`500 Internal Server Error`) para o cliente!

```mermaid
sequenceDiagram
    autonumber
    participant M as MockMvc (Cliente HTTP)
    participant C as ProdutoController
    participant S as ProdutoService (@MockitoBean)
    participant E as GlobalExceptionHandler (@RestControllerAdvice)

    M->>C: GET /api/produtos/SKU-INEXISTENTE
    C->>S: buscarPorSku("SKU-INEXISTENTE")
    S-->>C: Lança RecursoNaoEncontradoException("Produto não encontrado")
    C-->>E: Exceção capturada pelo @ExceptionHandler
    E-->>M: HTTP 404 Not Found + JSON padronizado (ApiErroResponse)
```

### Nosso Contrato Padronizado de Erro (`ApiErroResponse.java` + `GlobalExceptionHandler.java`)

| Exceção Lançada na Regra de Negócio | Status HTTP Retornado | Corpo JSON (`ApiErroResponse`) |
| :--- | :--- | :--- |
| **`RecursoNaoEncontradoException`** | **`404 Not Found`** | `{"status": 404, "erro": "Recurso não encontrado", "mensagem": "...", "timestamp": "..."}` |
| **`RegraNegocioException`** | **`422 Unprocessable Entity`** | `{"status": 422, "erro": "Violação de regra de negócio", "mensagem": "...", "timestamp": "..."}` |
| **`IllegalArgumentException`** | **`400 Bad Request`** | `{"status": 400, "erro": "Requisição inválida", "mensagem": "...", "timestamp": "..."}` |

---

## Slide 6 — 3. Testando os Cenários de Erro HTTP (`404` e `422`) no `MockMvc`

Com o `MockMvc`, testamos se o `GlobalExceptionHandler` traduz as exceções do Service para o JSON e o Status HTTP corretos:

```java
@Test
@DisplayName("GET /api/produtos/{sku} deve retornar 404 Not Found quando SKU não existir")
void deveRetornar404QuandoSkuNaoExistir() throws Exception {
    // 1. Arrange — Simulamos o Service lançando a exceção de domínio
    when(produtoService.buscarPorSku("INEXISTENTE"))
            .thenThrow(new RecursoNaoEncontradoException("Produto com SKU INEXISTENTE não encontrado."));

    // 2. Act & 3. Assert — Validamos que o GlobalExceptionHandler devolveu 404 + JSON de erro!
    mockMvc.perform(get("/api/produtos/INEXISTENTE"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.erro").value("Recurso não encontrado"))
            .andExpect(jsonPath("$.mensagem").value("Produto com SKU INEXISTENTE não encontrado."));
}
```

---

## Slide 7 — 4. Quadro Comparativo: Aula 02 (`@Mock`) vs. Aula 03 (`@MockitoBean` / `@WebMvcTest`)

| Critério | Teste Unitário de Service (Aula 02) | Teste de Fatia Web / Controller (Aula 03) |
| :--- | :--- | :--- |
| **Anotação na Classe** | `@ExtendWith(MockitoExtension.class)` | `@WebMvcTest(ProdutoController.class)` |
| **Sobe Contexto do Spring?** | **Não!** Roda puro na JVM | **Sim, parcial** (apenas a camada Web/MVC) |
| **Como cria o Dublê?** | `@Mock` + `@InjectMocks` (Mockito puro) | **`@MockitoBean`** (ou `@MockBean`) registrado no Spring Context |
| **Quem faz a chamada no Act?** | Chamada direta de método Java (`service.buscar(...)`) | **`mockMvc.perform(get("/api/..."))`** |
| **O que é validado no Assert?** | Retorno do objeto Java, exceções e `verify()` no Repository | **Status HTTP (`200`, `201`, `404`, `422`), Headers e `jsonPath("$...")`** |

---

## Slide 8 — 5. Dinâmica da Aula 03: Pesquisa Guiada + Mão na Massa

### 🔎 Parte 2 — Pesquisa Individual Guiada (4 Questões)

### 🛠️ Parte 3 — Exercício Prático: `PedidoControllerTest` `PrdutoControllerTest` (`com.ada.demo.aula03`)

