package com.ada.aulas.aula05;

/**
 * Resultado detalhado do processamento de fechamento de um pedido (Checkout).
 */
public record ResumoCheckout(
        double subtotal,
        double valorDesconto,
        double valorFrete,
        double valorAcrescimoJuros,
        double valorFinal,
        int parcelas,
        double valorParcela
) {
}
