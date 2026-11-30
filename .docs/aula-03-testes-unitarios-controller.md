# Aula 03 — Testes Unitários na Camada de Controle (`@WebMvcTest` e `MockMvc`)

> **Módulo:** Testes Automatizados  
> **Objetivo da aula:** Compreender o que deve ser validado na camada de controle (`@RestController`) de uma API Spring Boot, entender o conceito de *Test Slices* (`@WebMvcTest`), simular requisições HTTP com **`MockMvc`** e isolar a camada de serviço com **`@MockitoBean`**.

---

## 1. Estudo de Caso: Como testar a camada de controle de uma aplicação Spring Boot?

### O Cenário Real: O Contrato HTTP com o Frontend

Na Aula 02, garantimos que nossas regras de negócio dentro de [`ProdutoService`](../src/main/java/com/ada/demo/aula02/ProdutoService.java) e [`PedidoService`](../src/main/java/com/ada/demo/aula02/PedidoService.java) funcionam perfeitamente. Agora precisamos expor essas funcionalidades para o mundo externo (um aplicativo mobile ou um frontend Angular/React) através de **Controllers REST** ([`ProdutoController`](../src/main/java/com/ada/demo/aula03/ProdutoController.java)):

```java
@RestController
@RequestMapping("/produtos")
public class ProdutoController {

    private final ProdutoService produtoService;

    public ProdutoController(ProdutoService produtoService) {
        this.produtoService = produtoService;
    }

    @PostMapping
    public ResponseEntity<Produto> cadastrar(@RequestBody Produto produto) {
        Produto salvo = produtoService.cadastrar(produto);
        return ResponseEntity.status(HttpStatus.CREATED).body(salvo);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Produto> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(produtoService.buscarPorId(id));
    }
}
```

### Por que NÃO basta testar o Controller dando `new ProdutoController(service)`?

À primeira vista, poderíamos pensar em testar o `ProdutoController` da mesma forma que fizemos na Aula 02 (apenas chamando o método Java `controller.cadastrar(produto)`). Mas pense: **o que pode dar errado em uma chamada HTTP real que uma chamada direta ao método Java jamais perceberia?**

1. **Roteamento e Verbos HTTP:** E se alguém esquecer a anotação `@PostMapping` ou digitar a URL errada em `@RequestMapping("/produto")` (no singular) enquanto o frontend chama `/produtos`?
2. **Serialização e Desserialização JSON (Jackson):** E se o JSON enviado no `@RequestBody` não estiver sendo convertido corretamente para o objeto Java, ou um campo da resposta sair com o nome errado?
3. **Variáveis de Rota e Parâmetros:** E se o `@PathVariable Long id` não corresponder ao `{id}` declarado na rota?
4. **Status HTTP e Tratamento de Exceções (`@RestControllerAdvice`):** Quando o `ProdutoService` lança uma `RecursoNaoEncontradoException`, quem garante que a API devolve **HTTP `404 Not Found`** com um JSON padronizado, e não um erro genérico **HTTP `500 Internal Server Error`**?

> [!IMPORTANT]
> **O Papel da Camada de Controle:** O Controller não existe para conter regras de negócio complexas — ele existe para **traduzir o protocolo HTTP (rotas, verbos, cabeçalhos, JSON e status codes) para chamadas à camada de serviço**. Portanto, testar um Controller exige simular requisições HTTP!

---

## 2. Testando a Fatia Web com `@WebMvcTest`, `MockMvc` e `@MockitoBean`

Para testar a camada HTTP sem o peso de subir o banco de dados ou todas as classes da aplicação, o Spring Boot oferece o conceito de **Fatia de Teste (*Test Slice*)** através da anotação **`@WebMvcTest`**.

```mermaid
flowchart LR
    subgraph Slice["Fatia Web (@WebMvcTest)"]
        M["MockMvc<br/>(Simulador HTTP)"] -- "POST /produtos (JSON)" --> C["ProdutoController<br/>(@RestController)"]
        C -- "Chama método" --> S["ProdutoService<br/>(@MockitoBean — Mockado)"]
        S -. "Lança Exceção" .-> E["GlobalExceptionHandler<br/>(@RestControllerAdvice)"]
        C -- "201 Created + JSON" --> M
        E -. "404 / 422 / 400 + JSON" .-> M
    end
```

### Ferramentas Essenciais nos Testes de Controller

| Componente | O que faz? |
| :--- | :--- |
| **`@WebMvcTest(ProdutoController.class)`** | Sobe **apenas** a infraestrutura Web do Spring (o Controller indicado, conversores JSON Jackson e `@RestControllerAdvice`), ignorando `@Service` e `@Repository` reais. |
| **`MockMvc`** | Permite disparar requisições HTTP falsas (`GET`, `POST`, `PUT`, `PATCH`, `DELETE`) sem precisar abrir uma porta TCP/Tomcat real. |
| **`@MockitoBean`** *(ou `@MockBean` em versões anteriores ao Spring Boot 3.4)* | Cria um Mock do Mockito para o `Service` e o registra dentro do contexto do Spring para ser injetado no `Controller`. |
| **`ObjectMapper`** | Converte objetos Java em strings JSON (e vice-versa) para enviarmos no corpo (`.content(...)`) das requisições `POST`/`PUT`/`PATCH`. |
| **`jsonPath("$.campo")`** | Inspeciona campos específicos dentro do JSON retornado na resposta HTTP. |

---

### Exemplo Prático: Testando `ProdutoController`

Veja como testamos os endpoints de [`ProdutoController`](../src/main/java/com/ada/demo/aula03/ProdutoController.java) em [`ProdutoControllerTest`](../src/test/java/com/ada/demo/aula03/ProdutoControllerTest.java):

```java
@WebMvcTest(ProdutoController.class)
class ProdutoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProdutoService produtoService;

    @Test
    @DisplayName("POST /produtos - Deve retornar 201 Created e o JSON do produto cadastrado")
    void deveCadastrarProdutoERetornar201() throws Exception {
        // 1. Arrange
        Produto entrada = new Produto(null, "Notebook Gamer", "NOTE-001", 4500.0, 10, true);
        Produto salvo = new Produto(1L, "Notebook Gamer", "NOTE-001", 4500.0, 10, true);

        when(produtoService.cadastrar(any(Produto.class))).thenReturn(salvo);

        // 2. Act & 3. Assert
        mockMvc.perform(post("/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(entrada)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.nome").value("Notebook Gamer"))
                .andExpect(jsonPath("$.sku").value("NOTE-001"));

        verify(produtoService).cadastrar(any(Produto.class));
    }

    @Test
    @DisplayName("GET /produtos/{id} - Deve retornar 404 Not Found quando o produto não existir")
    void deveRetornar404QuandoProdutoNaoExistir() throws Exception {
        // 1. Arrange
        when(produtoService.buscarPorId(999L))
                .thenThrow(new RecursoNaoEncontradoException("Produto não encontrado com ID: 999"));

        // 2. Act & 3. Assert
        mockMvc.perform(get("/produtos/{id}", 999L)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.erro").value("Produto não encontrado com ID: 999"));
    }
}
```

---

## 3. Comparando as Abordagens de Teste no Spring Boot

Veja a diferença entre os tipos de teste que já estudamos e o teste de integração completo que veremos na Aula 06:

| Característica | `@ExtendWith(MockitoExtension.class)` (Aula 02) | `@WebMvcTest(Controller.class)` (Aula 03) | `@SpringBootTest` (Aula 06) |
| :--- | :--- | :--- | :--- |
| **Foco do teste** | Regras de negócio do `@Service` | Rotas, JSON, Status HTTP e `@RestController` | Integração ponta a ponta (Web + Service + Banco) |
| **Como cria o Mock?** | `@Mock` + `@InjectMocks` (puro Mockito) | `@MockitoBean` (ou `@MockBean` no Spring < 3.4) | Usa os Beans reais (banco em memória H2) |
| **Testa rotas e JSON?** | ❌ Não | ✅ Sim (via `MockMvc`) | ✅ Sim |
| **Sobe banco de dados?** | ❌ Não | ❌ Não | ✅ Sim |

> [!TIP]
> **Por que usamos `any(Produto.class)` no `when(produtoService.cadastrar(any(Produto.class)))`?**  
> Quando o `MockMvc` envia um JSON na requisição `POST`, o Jackson cria uma **nova instância** de `Produto` em memória ao desserializar o JSON. Como a classe `Produto` não sobrescreve `equals()`/`hashCode()`, a instância criada pelo Jackson é diferente da instância `entrada` criada no teste. Usando `any(Produto.class)`, o Mockito aceita qualquer instância de `Produto` desserializada pelo Controller!

---

## 4. Pesquisa Individual Guiada (20 minutos)

Consulte a documentação oficial do **[Spring Boot Reference — Testing Webayan / WebMvcTest](https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html#testing.spring-boot-applications.spring-mvc-tests)** e responda às 4 questões abaixo:

1. **Escopo do `@WebMvcTest`:** Se você anotar sua classe de teste apenas com `@WebMvcTest` (sem especificar `ProdutoController.class` entre parênteses), quais classes o Spring Boot tentará carregar? Por que é uma boa prática informar explicitamente a classe do Controller que estamos testando?
2. **`@Mock` vs. `@MockitoBean` (ou `@MockBean`):** Por que não podemos usar apenas `@Mock` e `@InjectMocks` quando estamos fazendo um teste com `@WebMvcTest` e `MockMvc`? Qual é o papel do `@MockitoBean` dentro do `ApplicationContext` do Spring?
3. **Expressões `jsonPath`:** No `MockMvc`, usamos `jsonPath("$.nome")` para acessar um atributo na raiz do objeto JSON. Como escrevemos uma expressão `jsonPath` quando:
   * O retorno da API é uma **lista (array JSON)** e queremos verificar o atributo `nome` do **primeiro elemento** da lista?
   * O retorno possui um **objeto aninhado** (por exemplo, dentro do JSON de `Pedido`, queremos verificar o `sku` que está dentro do objeto `produto`)?
4. **Inspecionando a requisição no console:** Qual método podemos encadear no `mockMvc.perform(...).andDo(...)` quando um teste falha e queremos imprimir no console todos os detalhes da requisição enviada e da resposta HTTP recebida (headers, status e body)?

---

## 5. Exercícios Práticos de Fixação

Agora é a sua vez! No pacote `com.ada.demo.aula03`, temos o [`PedidoController.java`](../src/main/java/com/ada/demo/aula03/PedidoController.java) e o [`GlobalExceptionHandler.java`](../src/main/java/com/ada/demo/aula03/GlobalExceptionHandler.java).

Crie (ou complete) a classe de testes [`PedidoControllerTest.java`](../src/test/java/com/ada/demo/aula03/PedidoControllerTest.java) utilizando `@WebMvcTest(PedidoController.class)`, `MockMvc`, `ObjectMapper` e `@MockitoBean`:

### Exercício 1 — Criação de Pedido via `POST /pedidos` (Caminho Feliz)
Implemente o teste para o endpoint `POST /pedidos`:
* Monte um objeto `CriarPedidoRequest("cliente@ada.tech", 1L, 2)`.
* Configure o `@MockitoBean` de `PedidoService` para retornar um `Pedido` com `id = 100L`, `valorTotal = 2000.0` e `status = StatusPedido.CONFIRMADO`.
* Dispare o `post("/pedidos")` com `MediaType.APPLICATION_JSON` e verifique:
  1. Se o status HTTP retornado é **`201 Created`** (`status().isCreated()`).
  2. Se o JSON retornado contém `id = 100`, `emailCliente = "cliente@ada.tech"`, `valorTotal = 2000.0` e `status = "CONFIRMADO"`.
  3. Desafio: verifique também o campo aninhado `$.produto.sku` no JSON de resposta!

### Exercício 2 — Contratos de Erro HTTP no `POST /pedidos`
Implemente testes para garantir que o `PedidoController` + `GlobalExceptionHandler` devolvem os status HTTP corretos para cada tipo de falha lançada pelo `PedidoService`:
1. **HTTP `404 Not Found`:** Quando `pedidoService.criarPedido(...)` lança `RecursoNaoEncontradoException`, a API deve retornar status `404` e o JSON com `$.status = 404` e a mensagem em `$.erro`.
2. **HTTP `422 Unprocessable Entity`:** Quando `pedidoService.criarPedido(...)` lança `RegraNegocioException` (ex.: estoque insuficiente ou produto inativo), a API deve retornar status `422`.
3. **HTTP `400 Bad Request`:** Quando `pedidoService.criarPedido(...)` lança `IllegalArgumentException` (ex.: e-mail vazio ou quantidade zero), a API deve retornar status `400`.

### Exercício 3 (Desafio Extra) — Cancelamento de Pedido via `PATCH /pedidos/{id}/cancelamento`
Implemente os testes para o endpoint `PATCH /pedidos/{id}/cancelamento`:
1. **Cancelamento com sucesso:** Quando `pedidoService.cancelarPedido(50L)` retorna o pedido com `StatusPedido.CANCELADO`, o endpoint deve responder com **HTTP `200 OK`** e `$.status = "CANCELADO"`.
2. **Tentativa de cancelar pedido já enviado:** Quando `pedidoService.cancelarPedido(51L)` lança `RegraNegocioException`, o endpoint deve responder com **HTTP `422 Unprocessable Entity`** e a mensagem de erro correspondente no JSON.
