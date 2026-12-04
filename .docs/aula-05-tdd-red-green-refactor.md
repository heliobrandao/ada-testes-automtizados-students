# Aula 05 — TDD na Prática: O Ciclo Red → Green → Refactor

> **Módulo:** Testes Automatizados  
> **Objetivo da aula:** Dominar o ritmo das três etapas do ciclo **Red → Green → Refactor**, compreender como utilizar testes para corrigir bugs com segurança e praticar a **refatoração de código complexo/legado** protegido por uma suíte de testes automatizados.

---

## 1. Estudo de Caso: Utilização do Red → Green → Refactor em um Exemplo Real

### O Problema do "Funciona, então não mexe!"

Na Aula 04, vimos como transformar requisitos em testes antes de programar. Mas o que acontece depois que o código começa a crescer na vida real?

Imagine que nosso E-Commerce precisa calcular o fechamento completo de um pedido ([`FechamentoPedidoService`](../src/main/java/com/ada/demo/aula05/FechamentoPedidoService.java)), combinando descontos por forma de pagamento (`PIX`, `BOLETO`, `CARTAO`), regras de frete por peso/valor/VIP e juros de parcelamento.

Sem disciplina de refatoração, é muito comum vermos métodos assim nas empresas:

```java
// ❌ Exemplo de código que "funciona", mas é difícil de ler, manter e evoluir:
public ResumoCheckout calcularCheckout(double s, double p, boolean vip, FormaPagamento fp, int parc) {
    if (s <= 0 || p <= 0 || fp == null) throw new IllegalArgumentException("Erro");
    if (parc < 1 || parc > 12 || (fp != FormaPagamento.CARTAO_PARCELADO && parc > 1))
        throw new RegraNegocioException("Parcela inválida");
    double d = 0;
    if (fp == FormaPagamento.PIX) d = s * 0.10;
    else if (fp == FormaPagamento.BOLETO) d = s * 0.05;
    double f = 0;
    if (!vip && s < 500.0) {
        if (p <= 5.0) f = 20.0;
        else f = 40.0;
    }
    double j = (fp == FormaPagamento.CARTAO_PARCELADO && parc > 6) ? s * 0.05 : 0.0;
    double vf = s - d + f + j;
    return new ResumoCheckout(s, d, f, j, vf, parc, vf / parc);
}
```

Por que os desenvolvedores têm medo de limpar (refatorar) um código como esse quando ele está em produção?
* **Medo de quebrar o que já funciona:** Se não houver testes automatizados rápidos, qualquer mudança em um `if` pode introduzir um bug silencioso no cálculo de juros ou frete.

> [!IMPORTANT]
> **O Segredo do Ciclo Red → Green → Refactor:** Nós separamos o momento de **"fazer funcionar"** (*Green*) do momento de **"deixar o código limpo e bem desenhado"** (*Refactor*). Com os testes passando no verde, você tem liberdade total para limpar o código sem medo!

---

## 2. As Três Fases do Ciclo: Red → Green → Refactor

```mermaid
flowchart LR
    RED["🔴 1. RED (Falhar)<br/>Escreva um teste para a nova regra<br/>ou bug e veja-o falhar"] --> GREEN["🟢 2. GREEN (Passar)<br/>Escreva o código mais simples<br/>para o teste ficar verde"]
    GREEN --> REFACTOR["🔵 3. REFACTOR (Limpar)<br/>Melhore nomes, extraia métodos e<br/>remova duplicações mantendo o verde"]
    REFACTOR --> RED
```

### O que fazemos (e o que NÃO fazemos) em cada etapa?

| Etapa | Objetivo Principal | Mentalidade do Desenvolvedor |
| :--- | :--- | :--- |
| **🔴 1. Red** | Expressar o que o código *deve* fazer através de um teste que falha. | *"Qual é o próximo comportamento ou bug que preciso resolver? O teste falhou pelo motivo certo?"* |
| **🟢 2. Green** | Fazer o teste passar da forma mais direta possível. | *"Ainda não preciso me preocupar com a arquitetura perfeita; primeiro quero ver a barra ficar verde."* |
| **🔵 3. Refactor** | Melhorar a legibilidade e estrutura interna do código **sem alterar seu comportamento externo**. | *"Agora que tenho testes verdes me protegendo, onde há números mágicos, nomes ruins, duplicação ou métodos longos?"* |

---

### Na Prática: Antes vs. Depois da Etapa *Refactor*

Compare o método confuso do início da aula com a versão refatorada em [`FechamentoPedidoService.java`](../src/main/java/com/ada/demo/aula05/FechamentoPedidoService.java), protegida pelos testes de [`FechamentoPedidoServiceTest.java`](../src/test/java/com/ada/demo/aula05/FechamentoPedidoServiceTest.java):

```java
// ✅ Após a etapa REFACTOR: cada responsabilidade em um método coeso e constantes nomeadas
public ResumoCheckout calcularCheckout(
        double subtotal,
        double pesoKg,
        boolean clienteVip,
        FormaPagamento formaPagamento,
        int parcelas
) {
    validarParametros(subtotal, pesoKg, formaPagamento, parcelas);

    double valorDesconto = calcularDesconto(subtotal, formaPagamento);
    double valorFrete = calcularFrete(subtotal, pesoKg, clienteVip);
    double valorAcrescimoJuros = calcularJurosParcelamento(subtotal, formaPagamento, parcelas);

    double valorFinal = subtotal - valorDesconto + valorFrete + valorAcrescimoJuros;
    double valorParcela = valorFinal / parcelas;

    return new ResumoCheckout(
            subtotal, valorDesconto, valorFrete, valorAcrescimoJuros, valorFinal, parcelas, valorParcela
    );
}
```

### Principais Técnicas de Refatoração Segura

1. **Extrair Constantes (*Extract Constant*):** Substituir números mágicos soltos no código (`0.10`, `500.0`, `20.0`) por constantes expressivas (`DESCONTO_PIX`, `LIMITE_FRETE_GRATIS`).
2. **Extrair Método (*Extract Method*):** Quebrar um método longo em métodos privados pequenos onde o próprio nome explica o que está sendo calculado (`calcularFrete`, `calcularJurosParcelamento`).
3. **Cláusulas de Guarda (*Guard Clauses*):** Validar parâmetros inválidos logo no início do método e retornar/lançar exceção imediatamente, evitando `if/else` profundamente aninhados.
4. **Modernização da Linguagem:** Substituir cadeias repetitivas de `if / else if` por `switch expressions` modernas do Java.

---

## 3. Usando Red → Green → Refactor para Caçar e Corrigir Bugs

Quando um bug é reportado em produção, a tentação imediata é abrir a classe de negócio, mexer no `if` e dar *commit*. No fluxo profissional com TDD, seguimos **3 passos obrigatórios**:

1. **🔴 Red (Reproduzir o Bug):** Escreva um teste automatizado com os dados exatos que causaram o bug em produção. Execute o teste e **confirme que ele falha**. (Se o teste passar, você ainda não entendeu o bug!)
2. **🟢 Green (Corrigir o Bug):** Altere o código de produção para corrigir o defeito e execute toda a suíte de testes até ficar 100% verde.
3. **🔵 Refactor (Limpar):** Se o código ao redor do bug estava confuso (o que provavelmente causou o erro original!), refatore-o mantendo os testes verdes. Esse teste ficará para sempre na suíte como um **Teste de Regressão**.

---

## 4. Pesquisa Individual Guiada (20 minutos)

Consulte as referências do módulo sobre **Refatoração e TDD** e responda às 4 questões abaixo:

1. **Definição formal de Refatoração (Martin Fowler):** Qual é a diferença técnica entre **refatorar** um código e **adicionar/alterar uma funcionalidade**? Por que nunca devemos misturar uma mudança de regra de negócio no mesmo *commit* ou passo em que estamos apenas refatorando?
2. **Code Smells (Maus Cheiros no Código):** Cite e explique pelo menos **3 *Code Smells*** clássicos (ex.: *Long Method*, *Magic Numbers*, *Duplicated Code*, *Primitive Obsession*) que servem de gatilho para aplicarmos a etapa **Refactor**.
3. **O que significa *Baby Steps* (Passos de Bebê)?** No ciclo Red → Green → Refactor, por que dar passos pequenos (rodando os testes a cada 2 ou 3 minutos) costuma ser mais rápido do que passar 2 horas alterando 15 arquivos sem rodar nenhum teste?
4. **Refatorando os próprios testes:** A etapa **Refactor** vale apenas para o código de produção (`src/main/java`) ou também devemos refatorar o código de teste (`src/test/java`)? Como podemos reduzir código repetido na montagem de cenários (*Arrange*) de uma classe de teste?

---

## 5. Exercícios Práticos de Fixação

Hora de colocar o ciclo **Red → Green → Refactor** em prática! No pacote `com.ada.demo.aula05`, vamos trabalhar com o cálculo de comissões de vendedores ([`CalculadoraComissaoService`](../src/main/java/com/ada/demo/aula05/CalculadoraComissaoService.java), [`VendaMensal`](../src/main/java/com/ada/demo/aula05/VendaMensal.java) e [`NivelVendedor`](../src/main/java/com/ada/demo/aula05/NivelVendedor.java)).

Considere o seguinte código legado inicial entregue pela equipe anterior:

```java
// Código inicial com 1 bug escondido, 1 requisito faltando e estrutura precisando de refatoração:
public double calcularComissao(VendaMensal v) {
    if (v == null || v.nivel() == null || v.totalVendido() < 0 || v.devolucoesNoMes() < 0)
        throw new IllegalArgumentException("Dados inválidos");
    double p = 0;
    if (v.nivel() == NivelVendedor.JUNIOR) p = 0.03;
    else if (v.nivel() == NivelVendedor.PLENO) p = 0.05;
    else if (v.nivel() == NivelVendedor.SENIOR) p = 0.07;
    else if (v.nivel() == NivelVendedor.ESPECIALISTA) p = 0.10;
    if (v.totalVendido() >= 50000.0) p = p + 0.02;
    double c = v.totalVendido() * p;
    // BUG AQUI: a regra diz "a partir de R$ 10.000,00", mas o dev antigo colocou '> 10000.0'!
    if (v.bateuMetaEquipe() && v.totalVendido() > 10000.0) {
        c = c + 500.0;
    }
    return c;
}
```

### Exercício 1 — Caçando e Corrigindo um Bug com Red → Green
A regra de negócio determina que o bônus fixo de equipe (`+ R$ 500,00`) deve ser pago quando `bateuMetaEquipe == true` e o vendedor vendeu **a partir de R$ 10.000,00** (`>= 10000.0`).
1. **🔴 Red:** Escreva um teste em [`CalculadoraComissaoServiceTest.java`](../src/test/java/com/ada/demo/aula05/CalculadoraComissaoServiceTest.java) para um vendedor `PLENO` (`5%`) que bateu a meta da equipe e vendeu **exatamente `R$ 10.000,00`** (comissão esperada: `500 + 500 = R$ 1.000,00`). Veja o teste falhar no código legado!
2. **🟢 Green:** Corrija a condição de `>` para `>=` e veja o teste ficar verde.

### Exercício 2 — Nova Regra de Negócio via Red → Green (`Penalidade por Devoluções`)
A diretoria criou uma nova regra: **se o vendedor tiver mais de 5 devoluções no mês (`devolucoesNoMes > 5`), a comissão total calculada sofre uma penalidade de `-10%` (multiplica por `0.90`)**. Até 5 devoluções, não há penalidade.
1. **🔴 Red:** Escreva dois testes antes de mexer no código:
   * Um vendedor com `6` devoluções sofrendo a redução de `10%` na comissão.
   * Um vendedor no limite exato de `5` devoluções **sem** sofrer penalidade.
2. **🟢 Green:** Implemente a regra no `CalculadoraComissaoService` e faça os dois testes passarem!

### Exercício 3 (Desafio Refactor) — Limpando o Código Sob a Proteção dos Testes
Agora que todos os testes dos Exercícios 1 e 2 estão **verdes**:
1. **🔵 Refactor:** Refatore o método `calcularComissao` em [`CalculadoraComissaoService.java`](../src/main/java/com/ada/demo/aula05/CalculadoraComissaoService.java):
   * Substitua os números mágicos (`50000.0`, `10000.0`, `500.0`, `0.90`, `5`) por constantes nomeadas (`static final`).
   * Substitua a cadeia de `if / else if` dos níveis do vendedor por um `switch expression` limpo.
   * Extraia métodos privados auxiliares com nomes claros (`validarVenda`, `calcularComissaoPercentual`, `calcularBonusMetaEquipe`).
2. Rode a suíte `CalculadoraComissaoServiceTest` após cada pequena refatoração e garanta que **100% dos testes continuam verdes**!
