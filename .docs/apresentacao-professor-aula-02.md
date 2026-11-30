# Aula 02 — Testes Unitários na Camada de Serviço com Spring Boot e Mockito

**Prof. Wenceslau Neto · Ada Tech · Testes Automatizados (BE-JV-011)**

---

## Slide 1 — 1. O Problema: "Como Testar um `Service` Sem Subir o Banco de Dados?"

> 🎬 **Imagine o cenário:** Na Aula 01 testamos classes puras (`CalculadoraDesconto`), que não dependiam de ninguém. Mas no mundo real do **Spring Boot**, o nosso `ProdutoService` precisa chamar o `ProdutoRepository` (Banco de Dados) e o `PedidoService` precisa chamar o `NotificacaoService` (Servidor de E-mail/SMS)!

### O que acontece se o Teste Unitário tentar usar o Banco e o Servidor de E-mail reais?

| Problema | Impacto no Dia a Dia |
| :--- | :--- |
| **1. Lentidão extrema** | Subir o Spring Boot + Banco + Rede transforma um teste de `15ms` em `15 segundos` |
| **2. Fragilidade (*Flaky Tests*)** | Se o banco de homologação cair ou alguém apagar um registro, o seu teste quebra mesmo com a regra de negócio certa |
| **3. Efeitos colaterais indesejados** | Rodar `mvn test` dispararia e-mails reais para clientes ou cobraria cartões de crédito! |
| **4. Dificuldade de simular erros** | Como forçar um banco real a simular um produto inexistente ou um timeout no meio do teste? |

---

## Slide 2 — 1. A Solução: Isolamento com Dublês de Teste (*Mocks*)

Assim como no cinema um **dublê** substitui o ator principal nas cenas perigosas, nos Testes Unitários o **Mockito** cria objetos simulados (*Mocks*) que substituem o `Repository` e APIs externas!

```mermaid
flowchart LR
    T["🧪 ProdutoServiceTest<br/>(JUnit 5 + Mockito)"] -->|"Chama método real"| S["⚙️ ProdutoService<br/>(@InjectMocks — Alvo Real do Teste)"]
    S -->|"buscarPorSku('NOTE-01')"| M["🎭 ProdutoRepository<br/>(@Mock — Dublê Controlado em Memória)"]
    M -.->|"Devolve Optional.of(produto)<br/>instantaneamente (0ms, sem SQL!)"| S
```

### Regra de Ouro do Teste Unitário de Serviço:
- **O objeto sob teste (`ProdutoService` / `PedidoService`) é 100% REAL!**
- **As dependências externas dele (`ProdutoRepository`, `PedidoRepository`, `NotificacaoService`) são 100% MOCKS!**

---

## Slide 3 — 2. Os 5 Tipos de Dublês de Teste (Gerard Meszaros / Martin Fowler)

Nem todo dublê faz a mesma coisa. Conheça o vocabulário técnico de arquitetura:

| Tipo de Dublê | O que ele faz? | Como aparece no nosso código? |
| :--- | :--- | :--- |
| **1. Dummy** | Objeto passado apenas para preencher parâmetro, nunca é usado | Passar `null` ou um objeto vazio que o método ignora |
| **2. Fake** | Implementação funcional simplificada em memória | Banco em memória `H2` ou um `HashMap` fingindo ser banco |
| **3. Stub** | **Responde com dados pré-programados** quando chamado | `when(repository.findBySku("X")).thenReturn(Optional.of(p))` |
| **4. Spy** | Embrulha um objeto **real**, mantendo o comportamento original salvo onde você sobrescrever | `@Spy` do Mockito |
| **5. Mock** | Dublê programável que também **registra as interações** para verificarmos se foi chamado | `@Mock` + `verify(repository, times(1)).save(any())` |

---

## Slide 4 — 2. Configurando JUnit 5 + Mockito (`@ExtendWith(MockitoExtension.class)`)

Para testar um `@Service` em milissegundos, **NÃO usamos `@SpringBootTest`**! Usamos a extensão leve do Mockito:

```java
@ExtendWith(MockitoExtension.class) // Inicializa os mocks em milissegundos (SEM subir o Spring!)
class ProdutoServiceTest {

    @Mock
    private ProdutoRepository produtoRepository; // 1. Cria o dublê da interface JPA

    @InjectMocks
    private ProdutoService produtoService;       // 2. Instancia o Service real injetando o Mock no construtor!
}
```

> 💡 **Por que a Injeção por Construtor no `ProdutoService` é uma boa prática?**
>
> Quando declaramos `public ProdutoService(ProdutoRepository repository)`, o `@InjectMocks` (ou até mesmo um `new ProdutoService(mock)` manual) injeta o dublê de forma explícita, segura e sem depender de reflexão privada em campos `@Autowired`!

---

## Slide 5 — 3. Dominando o Mockito: `when(...).thenReturn(...)` e `verify(...)`

No padrão **AAA (*Arrange, Act, Assert*)**, o Mockito entra no **Arrange** (programando o Stub) e no **Assert** (verificando interações no Mock):

```java
@Test
@DisplayName("Deve cadastrar produto com sucesso quando SKU ainda não existir")
void deveCadastrarProdutoComSucesso() {
    // 1. ARRANGE — Ensinamos o Mock a responder
    Produto novo = new Produto(null, "Mouse Gamer", "MOU-01", 250.0, 10);
    when(produtoRepository.existsBySku("MOU-01")).thenReturn(false);
    when(produtoRepository.save(any(Produto.class)))
            .thenReturn(new Produto(1L, "Mouse Gamer", "MOU-01", 250.0, 10));

    // 2. ACT — Chamamos o Service REAL
    Produto salvo = produtoService.cadastrarProduto(novo);

    // 3. ASSERT — Validamos o retorno E o comportamento com verify()!
    assertNotNull(salvo.getId());
    assertEquals("MOU-01", salvo.getSku());
    verify(produtoRepository, times(1)).save(novo);
}
```

---

## Slide 6 — 3. Garantindo que um Efeito Colateral NÃO Aconteceu (`never()`)

E quando uma regra de negócio **proíbe** o cadastro (ex.: SKU duplicado ou preço negativo)?
Não basta apenas usar `assertThrows(...)` — precisamos garantir que o método **NÃO chamou o `repository.save(...)` antes de lançar a exceção**!

```java
@Test
@DisplayName("Deve lançar RegraNegocioException e NÃO salvar no banco quando SKU já existir")
void deveLancarExcecaoQuandoSkuJaExistir() {
    // 1. Arrange
    Produto duplicado = new Produto(null, "Teclado", "TEC-01", 300.0, 5);
    when(produtoRepository.existsBySku("TEC-01")).thenReturn(true);

    // 2. Act & 3. Assert (Valida a exceção lançada)
    assertThrows(
            RegraNegocioException.class,
            () -> produtoService.cadastrarProduto(duplicado)
    );

    // 3. Assert de Comportamento: Garante que o banco NUNCA foi acionado para gravar!
    verify(produtoRepository, never()).save(any());
}
```

---

## Slide 7 — 4. Inspecionando o Objeto Enviado ao Banco com `ArgumentCaptor`

> 🕵️‍♂️ **Pergunta Clássica:** *"E se o método do Service cria ou modifica um objeto `Pedido` lá dentro antes de chamar `pedidoRepository.save(pedido)`? Como eu confiro se o status foi alterado para `CONFIRMADO` e o total foi calculado certo antes de salvar?"*

Usamos o **`ArgumentCaptor<T>`** para "fotografar" o argumento exato que o Service entregou ao Mock:

```mermaid
sequenceDiagram
    autonumber
    participant Test as PedidoServiceTest
    participant Svc as PedidoService (Real)
    participant Repo as PedidoRepository (@Mock)

    Test->>Svc: criarPedido("cliente@ada.com", "NOTE-01", 2)
    Note right of Svc: Busca produto (R$ 3000),<br/>dá baixa no estoque,<br/>cria Pedido com total R$ 6000<br/>e status CONFIRMADO
    Svc->>Repo: save(pedidoCriadoInternamente)
    Repo-->>Test: ArgumentCaptor<Pedido> captura o objeto exato passado no save()!
    Note over Test: assertEquals(6000.0, pedidoCapturado.getValorTotal())<br/>assertEquals(CONFIRMADO, pedidoCapturado.getStatus())
```

```java
ArgumentCaptor<Pedido> pedidoCaptor = ArgumentCaptor.forClass(Pedido.class);
verify(pedidoRepository).save(pedidoCaptor.capture());

Pedido pedidoEnviadoAoBanco = pedidoCaptor.getValue();
assertEquals(6000.0, pedidoEnviadoAoBanco.getValorTotal());
assertEquals(StatusPedido.CONFIRMADO, pedidoEnviadoAoBanco.getStatus());
```

---

## Slide 8 — 5. Armadilhas Comuns com Mockito (O que Evitar!)

| ❌ Anti-Padrão | Por que é perigoso? | ✅ Como Fazer Certo |
| :--- | :--- | :--- |
| **Fazer Mock da própria classe que você quer testar** (`@Mock ProdutoService`) | Você estará testando o Mockito, e não o seu código! | A classe testada é sempre **real** (`@InjectMocks`); só as dependências são `@Mock` |
| **`Stubbing` desnecessário (`UnnecessaryStubbingException`)** | Configurar `when(...)` que o caminho do teste nunca chama polui o teste | O Mockito no JUnit 5 funciona em modo **Strict** e avisa quando há `when()` inútil |
| **Abusar de `verify()` em métodos de leitura simples** | Deixa o teste acoplado a detalhes internos | Use `assertEquals` para validar retornos e reserve `verify()` para **efeitos colaterais** (`save`, `delete`, envio de e-mail) |

---

## Slide 9 — 6. Dinâmica da Aula 02: Pesquisa Guiada + Mão na Massa

### 🔎 Parte 2 — Pesquisa Individual Guiada (4 Questões)

### 🛠️ Parte 3 — Exercício Prático: `PedidoServiceTest` (`com.ada.demo.aula02`)

