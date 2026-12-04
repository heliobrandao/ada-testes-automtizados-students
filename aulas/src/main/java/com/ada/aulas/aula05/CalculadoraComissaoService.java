package com.ada.aulas.aula05;

import org.springframework.stereotype.Service;

/**
 * Serviço de cálculo de comissão mensal (Gabarito já refatorado dos Exercícios da Aula 05).
 *
 * <p>Regras de negócio:
 * <ul>
 *   <li><b>Validação:</b> Total vendido não pode ser negativo e devoluções não podem ser negativas ({@link IllegalArgumentException}).</li>
 *   <li><b>Comissão base por nível:</b>
 *     <ul>
 *       <li>{@code JUNIOR}: 3% sobre o total vendido.</li>
 *       <li>{@code PLENO}: 5% sobre o total vendido.</li>
 *       <li>{@code SENIOR}: 7% sobre o total vendido.</li>
 *       <li>{@code ESPECIALISTA}: 10% sobre o total vendido.</li>
 *     </ul>
 *   </li>
 *   <li><b>Bônus de alta performance:</b> Vendas a partir de R$ 50.000,00 recebem +2% adicionais sobre o total vendido.</li>
 *   <li><b>Bônus de meta de equipe:</b> Se {@code bateuMetaEquipe} for {@code true} E o vendedor vendeu pelo menos
 *       R$ 10.000,00 no mês ({@code >= 10000.0}), soma-se um bônus fixo de R$ 500,00.</li>
 *   <li><b>Penalidade por excesso de devoluções:</b> Se o vendedor tiver mais de 5 devoluções no mês ({@code > 5}),
 *       a comissão total calculada sofre um desconto de 10% (multiplica por {@code 0.90}).</li>
 * </ul>
 */
@Service
public class CalculadoraComissaoService {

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
}
