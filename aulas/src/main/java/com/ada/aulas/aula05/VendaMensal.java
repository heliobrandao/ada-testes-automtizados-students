package com.ada.aulas.aula05;

/**
 * Dados de apuração mensal de vendas de um vendedor para cálculo de comissão.
 */
public record VendaMensal(
        String nomeVendedor,
        NivelVendedor nivel,
        double totalVendido,
        boolean bateuMetaEquipe,
        int devolucoesNoMes
) {
}
