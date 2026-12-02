# Aula 04 — Introdução ao TDD (Test-Driven Development) com Spring Boot

**Prof. Wenceslau Neto · Ada Tech · Testes Automatizados (BE-JV-011)**

---

## Slide 1 — 1. O Problema: "Escrever o Teste Depois do Código Prontinho..."

> 🎬 **Imagine o cenário:** O desenvolvedor passa 2 dias codificando um serviço complexo de cupons promocionais cheio de `if/else` aninhados, dependências acopladas e variáveis globais. Quando termina e "funciona na máquina dele", sobra meia hora antes do fim da Sprint para escrever os testes unitários.

### O que acontece quando deixamos os testes sempre para o final (*Test-After*)?

| Sintoma Clássico | Por que isso acontece? |
| :--- | :--- |
| **1. Código difícil de testar** | A classe foi desenhada sem pensar em como injetar dependências ou isolar regras |
| **2. Teste viciado na implementação** | O desenvolvedor escreve o teste copiando o código que já fez, em vez de testar o requisito de negócio |
| **3. Casos de borda esquecidos** | Só testa o caminho feliz porque "já deu a hora de abrir o Pull Request" |
| **4. Código a mais (*Over-engineering*)** | Cria métodos e parâmetros "para o futuro" que nenhum requisito pediu |

---

## Slide 2 — 1. O que é TDD (*Test-Driven Development*) — e o que NÃO é!

Criado/popularizado por **Kent Beck**, o **TDD (Desenvolvimento Guiado por Testes)** inverte a ordem tradicional: **usamos o teste como ferramenta de design e especificação antes de escrever a regra de produção!**

```mermaid
flowchart LR
    R["🔴 1. RED (Vermelho)<br/>Escreva um pequeno teste<br/>para um requisito que<br/>ainda NÃO existe (ou falha)"] --> G["🟢 2. GREEN (Verde)<br/>Escreva o código MÍNIMO<br/>e mais simples possível<br/>para o teste passar"]
    G --> F["🔵 3. REFACTOR (Refatorar)<br/>Melhore o design, nomes<br/>e remova duplicações<br/>mantendo os testes verdes!"]
    F -->|"Próxima regra de negócio"| R
```

### ⚠️ Desmistificando: TDD NÃO é...
- ❌ **NÃO é escrever todos os 30 testes da classe de uma vez só** antes de criar a classe!
- ✅ **É um micro-ciclo iterativo (de 2 a 5 minutos por regra):** 1 teste pequeno que falha (`Red`) → código mínimo que passa (`Green`) → limpeza do código (`Refactor`) → próximo teste!

---

## Slide 3 — 2. As 3 Leis do TDD (Robert C. Martin / Uncle Bob)

Para treinar a disciplina do ciclo curto:

1. **Primeira Lei:** Você não deve escrever código de produção até que tenha escrito um teste unitário que falhe.
2. **Segunda Lei:** Você não deve escrever mais de um teste unitário do que o suficiente para falhar (e não compilar já conta como falhar!).
3. **Terceira Lei:** Você não deve escrever mais código de produção do que o suficiente para fazer o teste que está falhando passar (*Princípio YAGNI — You Aren't Gonna Need It*).

> 💡 **Como o TDD muda o Design da sua Classe?**
>
> Quando você escreve o teste primeiro, **você é o primeiro cliente da sua própria API**! Você decide primeiro: *"Qual é o melhor nome para este método? Quais parâmetros fazem sentido receber? O que ele deve retornar ou qual exceção deve lançar?"*

---

## Slide 4 — 2. Os 5benefícios Reais do TDD na Engenharia de Software

| Benefício | Como aparece no nosso código (`aula04`)? |
| :--- | :--- |
| **1. Especificação ExecutávelViva** | Os `@DisplayName` de `CupomDescontoServiceTest` documentam todas as regras de negócio do cupom e nunca ficam desatualizados |
| **2. Baixo Acoplamento desde o Berço** | Como o teste nasce primeiro, a classe já nasce recebendo o `CupomRepository` via construtor |
| **3. Foco Cirúrgico (*Simplicidade / KISS*)** | Você só escreve `if` ou regra no `CupomDescontoService` se houver um teste exigindo aquela regra |
| **4. Coragem para Refatorar** | No passo `Refactor`, você pode reorganizar métodos privados sem medo, pois a rede de segurança já está pronta |
| **5. Feedback Instantâneo** | Se um novo requisito quebrar uma regra anterior, você descobre em 2 segundos, não em homologação |

---

## Slide 5 — 3. Nosso Estudo de Caso de TDD: `CupomDescontoService` (`aula04`)

Vamos construir o motor de cupons do E-Commerce evoluindo **1 requisito por vez**:

| Iteração TDD | Requisito de Negócio (Transformado em `@Test` ANTES do Código) | Resultado no Código de Produção |
| :--- | :--- | :--- |
| **Ciclo 1** | Aplicar cupom válido (`ADA10`, 10% off) em compra de R$ 200 → deve retornar `R$ 180` e incrementar usos do cupom | Cria método `aplicarCupom`, busca no repository, aplica percentual e chama `save` |
| **Ciclo 2** | Cupom inexistente no banco → deve lançar `RecursoNaoEncontradoException` | Adiciona `.orElseThrow(...)` no `findByCodigo` |
| **Ciclo 3** | Cupom com data de validade expirada → deve lançar `RegraNegocioException` e **não** incrementar uso | Adiciona validação `cupom.isExpirado(LocalDate.now())` |
| **Ciclo 4** | Cupom que já atingiu o limite máximo de usos → deve lançar `RegraNegocioException` | Adiciona validação `cupom.atingiuLimiteDeUsos()` |
| **Ciclo 5** | Compra abaixo do valor mínimo exigido pelo cupom → deve lançar `RegraNegocioException` | Adiciona validação `valorCompra < cupom.getValorMinimoCompra()` |
| **Ciclo 6** | Teto máximo de desconto: desconto nunca pode deixar o pedido abaixo de R$ 0,00 | Adiciona `Math.max(0.0, ...)` |

---

## Slide 6 — 3. Por Dentro do Ciclo 1 e Ciclo 3 em `CupomDescontoServiceTest`

```java
@Test
@DisplayName("Ciclo 1: Deve aplicar desconto percentual de cupom válido e registrar uso no banco")
void deveAplicarDescontoDeCupomValido() {
    // Arrange — Especificamos o comportamento desejado antes mesmo da regra existir!
    Cupom cupom = new Cupom("ADA10", 10.0, LocalDate.now().plusDays(5), 100, 0, 50.0);
    when(cupomRepository.findByCodigo("ADA10")).thenReturn(Optional.of(cupom));

    // Act
    double valorFinal = service.aplicarCupom("ADA10", 200.0);

    // Assert
    assertEquals(180.0, valorFinal, 0.001);
    assertEquals(1, cupom.getQuantidadeUsos());
    verify(cupomRepository).save(cupom);
}
```

---

## Slide 7 — 4. Visão Pragmática de Mercado: Quando Usar TDD Estrito vs. Quando Adaptar?

> 🧠 **Conversa Franca de Engenharia Sênior:**
> *"No dia a dia real das empresas, os desenvolvedores usam TDD 100% do tempo para qualquer linha de código?"* — **NÃO!** Saber **quando** o TDD brilha é o que diferencia o dogmatismo da engenharia pragmática.

| Cenário Real do Projeto | Vale a pena usar TDD desde o minuto zero? | Por quê? |
| :--- | :--- | :--- |
| **1. Regras de Negócio Claras, Cálculos, Validações e Domínio (`Service`, `Domain`)** | ✅ **SIM! (O habitat natural do TDD)** | Você sabe as entradas e saídas esperadas; o TDD guia todas as ramificações e evita bugs lógicos |
| **2. Correção de Bug em Produção (*Bug Fix*)** | ✅ **SIM! (Obrigatório)** | Antes de consertar o bug, escreva o teste que reproduz o bug (`Red`), corrija o código (`Green`) e garanta que ele nunca mais volte! |
| **3. Exploração / Protótipo (*Spike*) de uma Biblioteca ou Layout Novo** | ⚠️ **Não no início (Faça o *Spike* primeiro)** | Quando você ainda está descobrindo como uma API externa funciona, explore primeiro e depois consolide com testes |
| **4. Código puramente estrutural / Boilerplate (`Entity` simples, `Config`)** | ⚠️ **Coberto por Testes de Integração** | Não há lógica ramificada para ser "guiada" por micro-ciclos unitários |

---

## Slide 8 — 5. Dinâmica da Aula 04: Pesquisa Guiada + Mão na Massa

### 🔎 Parte 2 — Pesquisa Individual Guiada (4 Questões)
1. **As 3 Fases (`Red → Green → Refactor`):** Por que é perigoso pular a fase *Refactor* assim que o teste fica verde?
2. **TDD como Ferramenta de Design:** Como escrever o teste antes ajuda a evitar classes gigantes e altamente acopladas?
3. **TDD em Correção de Bugs:** Por que sempre devemos escrever um teste falhando que reproduz o bug antes de alterar o código de produção?
4. **Princípio YAGNI no Passo *Green*:** Por que devemos escrever apenas o código suficiente para passar o teste atual?

### 🛠️ Parte 3 — Exercício Prático em TDD: `ProgramaFidelidadeService` (`com.ada.demo.aula04`)
- Seguindo a lista de requisitos no formato de especificação executável (`ProgramaFidelidadeServiceTest`), evoluir as regras de acúmulo e resgate de pontos:
  1. Acúmulo de 1 ponto a cada R$ 10 gastos (ou 2 pontos por R$ 10 para clientes VIP);
  2. Resgate de pontos convertendo em desconto no pedido;
  3. Bloqueio de resgate quando o saldo de pontos for insuficiente ou abaixo do mínimo de 100 pontos;
  4. Exceções para CPF não encontrado ou valores inválidos!
