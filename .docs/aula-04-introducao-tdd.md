# Aula 04 — Introdução ao TDD (Test Driven Development) com Spring Boot

> **Módulo:** Testes Automatizados  
> **Objetivo da aula:** Compreender o que é o Desenvolvimento Guiado por Testes (**TDD**), entender como escrever testes antes do código ajuda a desenhar contratos melhores e traduzir requisitos de negócio em especificações executáveis, e desenvolver uma visão crítica e pragmática sobre **quando usar** (e quando não usar) TDD no mundo real.

---

## 1. Estudo de Caso: Como utilizar TDD em uma aplicação Spring Boot?

### O Cenário Real: O Card de Requisitos da Black Friday

Nas Aulas 01 a 03, sempre seguimos o fluxo tradicional (*Test-Last*):
1. Primeiro escrevíamos toda a classe de negócio (`ProdutoService`, `ProdutoController`);
2. Depois criávamos a classe de teste para verificar o que já estava pronto.

Mas imagine que você acabou de pegar uma tarefa (*User Story*) no Jira para implementar o motor de **Cupons de Desconto** do nosso E-Commerce ([`CupomDescontoService`](../src/main/java/com/ada/demo/aula04/CupomDescontoService.java)), com 5 regras especificadas pelo Product Owner:

1. **RN01:** O código do cupom é obrigatório e o valor da compra deve ser maior que zero.
2. **RN02:** O código deve ignorar espaços nas pontas e diferenças de maiúsculas/minúsculas (`" ada10 "` → `"ADA10"`). Se o cupom não existir no banco, lançar `RecursoNaoEncontradoException`.
3. **RN03:** Cupons inativos ou com data de validade vencida devem ser recusados com `RegraNegocioException`.
4. **RN04:** Se o valor da compra for menor que o valor mínimo exigido pelo cupom, lançar `RegraNegocioException`.
5. **RN05:** Aplicar o percentual de desconto sobre o valor da compra, porém respeitando o **teto máximo de desconto** (`descontoMaximo`) do cupom.

### O que costuma acontecer quando codificamos tudo de uma vez sem testes?

* Tentamos segurar as 5 regras na cabeça ao mesmo tempo, escrevemos um método gigante e esquecemos um detalhe (como o `.trim().toUpperCase()` ou o teto máximo).
* Criamos assinaturas de métodos confusas, difíceis de chamar e difíceis de testar depois.
* Quando finalmente vamos escrever os testes no final, ficamos com preguiça de testar todos os casos de borda ou viciamos o teste para apenas "confirmar" o código que já escrevemos.

> [!IMPORTANT]
> **A Virada de Chave do TDD:** No **Test Driven Development**, invertemos a ordem: pegamos **uma regra de negócio por vez**, escrevemos o `@Test` que representa aquela regra **antes** de escrevê-la no `Service`, vemos o teste falhar e só então escrevemos o código de produção para fazê-lo passar.

---

## 2. O que é TDD e Como Ele Guia o Design do Código?

No TDD, o teste deixa de ser apenas uma ferramenta de verificação no final do projeto e passa a ser uma **ferramenta de especificação e design**:

```mermaid
flowchart LR
    REQ["📋 Requisito de Negócio<br/>(Ex.: RN03 — Cupom Expirado)"] --> TEST["🔴 1. Escrever o Teste Primeiro<br/>(Definir entrada, chamada e saída esperada)"]
    TEST --> CODE["🟢 2. Implementar a Regra<br/>(Código focado em atender ao requisito)"]
    CODE --> NEXT["✨ 3. Próximo Requisito<br/>(Com toda a bateria anterior protegendo o código)"]
```

### Por que escrever o teste primeiro melhora o código?

1. **Você é o primeiro cliente da sua própria classe:** Ao escrever `cupomService.aplicarCupom("ADA10", 300.0)` no teste antes mesmo do método existir, você pensa primeiro em **como é mais limpo chamar o método**, e não nos detalhes internos de banco de dados.
2. **Código nasce 100% testável:** Quando você escreve o código antes do teste, é fácil acoplar dependências escondidas (`new`, métodos estáticos difíceis de mockar). No TDD, como o teste vem primeiro, você naturalmente projeta a classe com injeção de dependências limpa.
3. **Foco em uma coisa de cada vez:** Em vez de tentar resolver 10 regras simultaneamente, você transforma uma tarefa grande em 5 degraus pequenos e objetivos.

---

### Exemplo Prático: Construindo `CupomDescontoService` Guiado pelos Requisitos

Veja em [`CupomDescontoServiceTest`](../src/test/java/com/ada/demo/aula04/CupomDescontoServiceTest.java) como cada requisito do Product Owner vira um teste **antes** de implementarmos a linha correspondente em [`CupomDescontoService`](../src/main/java/com/ada/demo/aula04/CupomDescontoService.java):

```java
@Test
@DisplayName("RN05b - Deve limitar o desconto ao teto máximo quando o percentual ultrapassar o limite")
void deveLimitarDescontoAoTetoMaximo() {
    // 1. Arrange: 20% de R$ 1.000,00 seria R$ 200,00, mas o teto máximo é R$ 80,00
    Cupom cupomComTeto = new Cupom(4L, "TECH20", 20.0, 200.0, 80.0, LocalDate.now().plusDays(5), true);
    when(cupomRepository.findByCodigo("TECH20")).thenReturn(Optional.of(cupomComTeto));

    // 2. Act: Valor final esperado = 1000.0 - 80.0 = R$ 920,00
    double valorFinal = cupomService.aplicarCupom("TECH20", 1000.0);

    // 3. Assert
    assertEquals(920.0, valorFinal, 0.001);
}
```

Quando rodamos esse teste antes de implementar a regra do teto, ele falha retornando `800.0` (20% cheio) em vez de `920.0`. Aí adicionamos exatamente a cláusula que falta no `CupomDescontoService`:

```java
double valorDesconto = valorCompra * (cupom.getPercentualDesconto() / 100.0);

if (cupom.getDescontoMaximo() > 0 && valorDesconto > cupom.getDescontoMaximo()) {
    valorDesconto = cupom.getDescontoMaximo();
}
```

---

## 3. Visão Pragmática: Quando Usar (e Quando NÃO Usar) TDD no Mundo Real

TDD é uma ferramenta de engenharia, não um dogma religioso. Desenvolvedores seniores sabem escolher quando o TDD traz alto retorno sobre o investimento (ROI) e quando ele apenas gera burocracia:

| Cenário | Vale a pena usar TDD? | Por quê? |
| :--- | :--- | :--- |
| **Regras de negócio ricas, cálculos financeiros, impostos, cupons, validações cheias de bordas** | ✅ **Sim, muito!** | Escrever cada caso de borda como teste antes evita esquecer regras e garante que uma regra nova não quebre as anteriores. |
| **Correção de um Bug em Produção** | ✅ **Sim, sempre!** | Antes de mexer no código para consertar o bug, escreva um teste que reproduza exatamente o bug (veja falhar) e depois corrija o código. |
| **CRUD simples (apenas repassar dados do Controller para o Repository sem lógica)** | ❌ **Não** | Fazer TDD passo a passo para getters, setters ou um `repository.findAll()` sem regra de negócio atrasa o desenvolvimento sem agregar valor. |
| **Prototipação / Exploração (*Spike*)** | ❌ **Não** | Quando você ainda está descobrindo qual biblioteca usar ou desenhando uma prova de conceito, explore primeiro e escreva os testes quando o design estabilizar. |

---

## 4. Pesquisa Individual Guiada (20 minutos)

Consulte as referências da bibliografia do módulo (como o guia **[Spring Boot Testing](https://www.baeldung.com/spring-boot-testing)** e artigos sobre TDD em Java/Spring) e responda às 4 questões abaixo:

1. **As Três Leis do TDD (Robert C. Martin / Kent Beck):** Quais são as 3 regras clássicas que definem o ciclo básico do TDD? Em qual momento uma abordagem excessivamente rígida dessas regras pode atrapalhar a produtividade?
2. **Design de código e acoplamento:** Por que classes desenvolvidas com TDD raramente usam instanciação direta de dependências pesadas (como `new MeuClienteHttp()` dentro do método) ou métodos estáticos globais como `LocalDate.now()` quando precisam testar horários exatos?
3. **TDD em correção de defeitos (*Bugfixing*):** Se um cliente reporta que um cupom com data de validade igual ao dia de hoje (`LocalDate.now()`) está sendo recusado indevidamente, qual deve ser o **primeiro passo** de um desenvolvedor que aplica TDD antes de alterar o `if` no `CupomDescontoService`?
4. **Cobertura como consequência, não como meta:** Por que sistemas cujas regras de negócio foram desenvolvidas com TDD naturalmente apresentam alta cobertura de testes de branches (`if/else`), sem que a equipe precise "correr atrás de cobertura" no fim da Sprint?

---

## 5. Exercícios Práticos de Fixação (Desenvolvendo com TDD)

Agora é a sua vez de praticar o TDD de forma pragmática! No pacote `com.ada.demo.aula04`, você recebeu a entidade [`ContaFidelidade.java`](../src/main/java/com/ada/demo/aula04/ContaFidelidade.java) e o repositório [`ContaFidelidadeRepository.java`](../src/main/java/com/ada/demo/aula04/ContaFidelidadeRepository.java).

Sua missão é construir o [`ProgramaFidelidadeService.java`](../src/main/java/com/ada/demo/aula04/ProgramaFidelidadeService.java) e sua suíte [`ProgramaFidelidadeServiceTest.java`](../src/test/java/com/ada/demo/aula04/ProgramaFidelidadeServiceTest.java) seguindo a disciplina do TDD: **para cada requisito abaixo, escreva primeiro o método `@Test`, veja-o falhar, e em seguida implemente a regra no `Service`!**

### Exercício 1 — Validações de Conta e Bloqueio (`RN01` e `RN02`)
1. **RN01 (Existência e Valor Válido):**
   * Escreva um teste garantindo que `acumularPontos` lança `IllegalArgumentException` quando `valorCompra <= 0`.
   * Escreva um teste garantindo que `acumularPontos` lança `RecursoNaoEncontradoException` quando `contaRepository.findByEmailCliente(email)` retorna `Optional.empty()`.
   * Implemente essa validação inicial em `ProgramaFidelidadeService`.
2. **RN02 (Conta Bloqueada):**
   * Escreva um teste garantindo que, se a `ContaFidelidade` encontrada estiver com `isBloqueada() == true`, qualquer tentativa de `acumularPontos` ou `resgatarCashback` lança `RegraNegocioException` e **nunca** chama `contaRepository.save(...)`.
   * Implemente a regra no `Service` e veja o teste passar!

### Exercício 2 — Regras de Acúmulo de Pontos (`RN03`)
Desenvolva via TDD (teste primeiro → código depois) os 3 cenários de cálculo de `acumularPontos(emailCliente, valorCompra)`:
1. **Compras abaixo de R$ 50,00:** Não geram pontos extras. O método deve apenas retornar o `saldoPontos` atual da conta e **não** deve chamar `contaRepository.save(...)`.
2. **Cliente Comum (a partir de R$ 50,00):** Ganha **1 ponto a cada R$ 10,00 inteiros** da compra (ex.: uma compra de `R$ 85,00` gera `8` pontos). Deve somar ao saldo existente, chamar `contaRepository.save(conta)` e retornar o novo saldo.
3. **Cliente VIP (a partir de R$ 50,00):** Ganha **pontos em dobro (2x)** (ex.: uma compra de `R$ 85,00` gera `16` pontos).

### Exercício 3 (Desafio Extra) — Resgate de Cashback (`RN04` e `RN05`)
Desenvolva via TDD o método `double resgatarCashback(String emailCliente, int pontosParaResgatar)`:
1. **RN04 (Mínimo de 100 pontos e Saldo Suficiente):**
   * Escreva o teste verificando que tentar resgatar menos de `100` pontos (ex.: `90`) ou mais pontos do que o `saldoPontos` disponível na conta lança `RegraNegocioException` (sem salvar no banco).
   * Implemente a validação no `Service`.
2. **RN05 (Conversão em Reais e Abatimento de Saldo):**
   * Escreva o teste verificando que cada ponto resgatado vale **R$ 0,05** (ou seja, resgatar `200` pontos de uma conta com `300` pontos retorna **`R$ 10,00`** de cashback, reduz o saldo da conta para `100` pontos e chama `contaRepository.save(conta)`).
   * Implemente o cálculo final no `Service` e execute toda a suíte de testes!
