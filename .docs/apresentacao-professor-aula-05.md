# Aula 05 — TDD na Prática: O Ciclo Red → Green → Refactor

**Prof. Wenceslau Neto · Ada Tech · Testes Automatizados (BE-JV-011)**

---

## Slide 1 — 1. Do Conceito ao Teclado: Sentindo o Ritmo do TDD

> 🎬 **Onde estamos:** Na Aula 04 entendemos **por que** o TDD funciona como uma especificação executável. Hoje, na **Aula 05**, vamos colocar a mão na massa construindo um motor financeiro completo (**`FechamentoPedidoService`**) passo a passo através das 3 técnicas clássicas de evolução do TDD de Kent Beck!

### O que acontece em cada fase do nosso relógio TDD?

```mermaid
stateDiagram-v2
    [*] --> RED
    RED: 🔴 1. RED (Falha Intencional)\n• Escreva o teste da nova regra\n• Rode o JUnit e VEJA falhar pelo motivo certo!
    GREEN: 🟢 2. GREEN (Passar Rápido)\n• Sem preciosismo ainda!\n• Faça o teste ficar verde da forma mais direta
    REFACTOR: 🔵 3. REFACTOR (Design Limpo)\n• Extraia métodos, crie constantes, elimine duplicação\n• Rode os testes a cada mudança: continuam TODOS verdes!

    RED --> GREEN: Teste falhou como esperado
    GREEN --> REFACTOR: Todos os testes passaram
    REFACTOR --> RED: Próxima regra de negócio
```

---

## Slide 2 — 1. Por Que é Obrigatório VER o Teste Falhar no Passo `RED`?

> ⚠️ **Regra de Ouro:** *"Nunca confie em um teste que você nunca viu falhar!"*

### Os 3 perigos de um teste que já nasce verde de primeira:
1. **Falso Positivo:** O teste pode ter esquecido o `assertEquals` (ou estar comparando a variável esperada com ela mesma!).
2. **Condição Errada:** Você achou que estava testando uma regra nova, mas o código já caía em um `if` antigo por coincidência.
3. **Mensagem de Diagnóstico Ruim:** Quando o teste falha no passo `RED`, você confere se a mensagem de falha do JUnit explica claramente o que deu errado.

---

## Slide 3 — 2. As 3 Estratégias de Kent Beck para Sair do `RED` e Chegar ao `GREEN`

Como evoluir o código de produção sem dar um passo maior que a perna?

| Estratégia (Livro *TDD by Example*) | Como funciona? | Exemplo no nosso código (`aula05`) |
| :--- | :--- | :--- |
| **1. *Fake It ('Til You Make It)* (Fingir até implementar)** | No 1º teste, retorne uma constante fixa para validar a assinatura e o contrato. No 2º teste, substitua a constante pela variável/fórmula real. | Retornar `new ResumoCheckout(100, 0, 25, 125)` no 1º minuto para ver a barra verde, e generalizar logo em seguida |
| **2. *Triangulation* (Triangulação)** | Quando não temos certeza de como generalizar uma regra, escrevemos **2 ou mais exemplos diferentes** (ex.: pagamento `PIX` vs `CARTAO_CREDITO`) que nos forçam a escrever a lógica geral. | Testar `PIX` (5% desconto) e `CARTAO_PARCELADO` (3% juros) para triangular a regra de `FormaPagamento` |
| **3. *Obvious Implementation* (Implementação Óbvia)** | Se a operação é simples e você já tem total confiança nela, digite a implementação direta e rode o teste. | `if (subtotal <= 0) throw new IllegalArgumentException(...)` |

---

## Slide 4 — 2. Estudo de Caso Ao Vivo: `FechamentoPedidoService` (`aula05`)

Nosso desafio de Live Coding é construir o cálculo de fechamento de pedido (*Checkout*) que retorna um `record ResumoCheckout(subtotal, descontoOuAcrescimo, valorFrete, totalFinal)`:

| Ciclo TDD | Regra de Negócio Adicionada | O que muda do `Green` para o `Refactor`? |
| :--- | :--- | :--- |
| **Ciclo 1** | Compra padrão no `BOLETO` (`R$ 200`, não-VIP) → sem desconto, frete fixo `R$ 25,00`, total `R$ 225,00` | Cria estrutura base e record `ResumoCheckout` |
| **Ciclo 2** | Pagamento via **`PIX`** → concede **5% de desconto** sobre o subtotal | Extrai método privado `calcularAjusteFormaPagamento(...)` |
| **Ciclo 3** | Pagamento no **`CARTAO_PARCELADO`** → aplica **3% de acréscimo (juros)** sobre o subtotal | Usa `switch` expression moderno do Java 21 para `FormaPagamento` |
| **Ciclo 4** | **Frete Grátis (`R$ 0,00`)** para Cliente VIP **OU** quando o subtotal líquido for `>= R$ 500,00` | Extrai método `calcularFrete(valorLiquido, clienteVip)` e constante `LIMITE_FRETE_GRATIS` |
| **Ciclo 5** | **Desconto Extra VIP:** Cliente VIP ganha mais **R$ 20,00 de bônus** em compras a partir de `R$ 300,00` | Arredondamento monetário centralizado em `arredondar(double)` |
| **Ciclo 6** | **Guard Clauses:** Subtotal `<= 0` ou `FormaPagamento == null` lançam `IllegalArgumentException` | Validações limpas no topo do método |

---

## Slide 5 — 3. O Antes e Depois do Passo `REFACTOR` (Sem Medo de Quebrar!)

### 🟡 Como o código fica logo após os passos `GREEN` (Funcional, mas sujo):

```java
// Tudo misturado em um único método cheio de números mágicos ("Magic Numbers"):
public ResumoCheckout fecharPedido(double subtotal, FormaPagamento forma, boolean vip) {
    double ajuste = 0;
    if (forma == FormaPagamento.PIX) ajuste = -(subtotal * 0.05);
    else if (forma == FormaPagamento.CARTAO_PARCELADO) ajuste = subtotal * 0.03;
    if (vip && subtotal >= 300.0) ajuste -= 20.0;
    double liquido = subtotal + ajuste;
    double frete = (vip || liquido >= 500.0) ? 0.0 : 25.0;
    return new ResumoCheckout(subtotal, ajuste, frete, liquido + frete);
}
```

### 🔵 Como o código fica após o passo `REFACTOR` (Limpo, expressivo e com Java 21):

```java
public ResumoCheckout fecharPedido(double subtotal, FormaPagamento formaPagamento, boolean clienteVip) {
    validarEntrada(subtotal, formaPagamento);

    double ajusteFinanceiro = calcularAjusteFinanceiro(subtotal, formaPagamento, clienteVip);
    double valorLiquido = subtotal + ajusteFinanceiro;
    double valorFrete = calcularFrete(valorLiquido, clienteVip);
    double totalFinal = arredondar(valorLiquido + valorFrete);

    return new ResumoCheckout(arredondar(subtotal), arredondar(ajusteFinanceiro), valorFrete, totalFinal);
}
```

> 🛡️ **A Mágica do Refactor:** Como os 6 testes já estavam rodando em `20ms`, refatoramos o método inteiro em 1 minuto com **100% de certeza** de que nenhuma regra financeira foi alterada!

---

## Slide 6 — 4. Code Smells nos Próprios Testes (*Test Smells*)

O passo `Refactor` **também vale para o código de teste** (`*Test.java`)!

| Test Smell (Mau Cheiro no Teste) | Sintoma | Como Refatorar no Teste? |
| :--- | :--- | :--- |
| **1. *Obscure Test* (Teste Obscuro)** | Dezenas de linhas de `new` no Arrange que escondem o que realmente importa | Extrair métodos auxiliares (*Test Helpers* / *Object Mother*) ou `@BeforeEach` |
| **2. *Eager Test* (Teste Guloso)** | Um único método `@Test` tentando testar 5 regras diferentes ao mesmo tempo | Quebrar em métodos `@Test` focados, cada um com um `@DisplayName` específico |
| **3. *Magic Numbers* sem Contexto** | `assertEquals(455.0, res.totalFinal())` onde ninguém sabe de onde veio `455.0` | Usar nomes de variáveis claros no Arrange ou comentários curtos da fórmula |

---

## Slide 7 — 5. Dinâmica da Aula 05: Pesquisa Guiada + Mão na Massa

### 🔎 Parte 2 — Pesquisa Individual Guiada (4 Questões)
1. **Triangulação vs. *Fake It*:** Quando usar a técnica de Triangulação no TDD para chegar à regra geral?
2. **O Passo *Refactor*:** Quais melhorias de código limpo (*Clean Code*) devemos aplicar na fase *Refactor* e por que nunca devemos adicionar uma regra de negócio nova durante o *Refactor*?
3. **Refatorando Testes:** Por que a classe `*Test.java` merece o mesmo cuidado de legibilidade que o código de produção?
4. **Baby Steps (Passos de Bebê):** O que fazer quando você dá um passo grande demais no TDD e 4 testes começam a quebrar ao mesmo tempo?

### 🛠️ Parte 3 — Exercício Prático em Ciclos TDD: `CalculadoraComissaoService` (`com.ada.demo.aula05`)
- Construir em 7 ciclos `Red → Green → Refactor` o cálculo de comissão mensal de vendedores (`VendaMensal`, `NivelVendedor`):
  1. Percentual base por nível: `JUNIOR` (5%), `PLENO` (8%) e `SENIOR` (12%);
  2. Bônus de meta batida: `+R$ 500,00` fixos quando `valorVendido >= metaMensal`;
  3. Super-bônus de alta performance: `+2%` extras sobre o total vendido quando `valorVendido >= 2 * metaMensal`;
  4. Penalidade de estornos/devoluções: se `taxaDevolucao > 10%`, o vendedor perde o direito aos bônus extras (recebe apenas a comissão base);
  5. Validações para venda nula, valores negativos ou meta inválida!
