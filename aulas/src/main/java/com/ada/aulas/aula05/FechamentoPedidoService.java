package com.ada.aulas.aula05;

import com.ada.aulas.aula02.RegraNegocioException;
import org.springframework.stereotype.Service;

/**
 * Serviço de fechamento de pedido (Checkout)
 *
 * <p>Regras de negócio consolidadas:
 * <ul>
 *   <li><b>Validação:</b> Subtotal deve ser maior que zero; peso deve ser maior que zero;
 *       parcelas devem estar entre 1 e 12; pagamentos à vista (PIX, BOLETO, CARTAO_AVISTA) só aceitam 1 parcela.</li>
 *   <li><b>Desconto por forma de pagamento:</b>
 *     <ul>
 *       <li>{@code PIX}: 10% de desconto sobre o subtotal.</li>
 *       <li>{@code BOLETO}: 5% de desconto sobre o subtotal.</li>
 *       <li>{@code CARTAO_AVISTA} ou {@code CARTAO_PARCELADO}: 0% de desconto.</li>
 *     </ul>
 *   </li>
 *   <li><b>Frete:</b>
 *     <ul>
 *       <li>Grátis (`R$ 0,00`) para clientes VIP ou para compras com subtotal a partir de R$ 500,00.</li>
 *       <li>Caso contrário: taxa fixa de R$ 20,00 (até 5 kg) ou R$ 40,00 (acima de 5 kg).</li>
 *     </ul>
 *   </li>
 *   <li><b>Juros de parcelamento:</b>
 *     <ul>
 *       <li>{@code CARTAO_PARCELADO} em até 6x: sem juros.</li>
 *       <li>{@code CARTAO_PARCELADO} de 7x a 12x: acréscimo de 5% sobre o subtotal.</li>
 *     </ul>
 *   </li>
 * </ul>
 */
@Service
public class FechamentoPedidoService {

    public static final double DESCONTO_PIX = 0.10;
    public static final double DESCONTO_BOLETO = 0.05;
    public static final double LIMITE_FRETE_GRATIS = 500.0;
    public static final double FRETE_ATE_CINCO_QUILOS = 20.0;
    public static final double FRETE_ACIMA_CINCO_QUILOS = 40.0;

    public ResumoCheckout calcularCheckout(
            double subtotal,
            double pesoKg,
            boolean clienteVip,
            FormaPagamento formaPagamento,
            int parcelas
    ) {
        validarParametros(subtotal, pesoKg, formaPagamento, parcelas);

        double desconto = calcularDesconto(subtotal, formaPagamento);
        double frete = calcularFrete(subtotal, pesoKg, clienteVip);
        double juros = calcularJurosParcelamento(subtotal, formaPagamento, parcelas);

        double valorFinal = subtotal - desconto + frete + juros;
        double valorParcela = valorFinal / parcelas;

        return new ResumoCheckout(
                subtotal,
                desconto,
                frete,
                juros,
                valorFinal,
                parcelas,
                valorParcela
        );
    }

    private double calcularJurosParcelamento(double subtotal, FormaPagamento formaPagamento, int parcelas) {
        double juros = 0.0;
        if (formaPagamento == FormaPagamento.CARTAO_PARCELADO && parcelas > 6) {
            juros = subtotal * DESCONTO_BOLETO;
        }
        return juros;
    }

    private double calcularFrete(double subtotal, double pesoKg, boolean clienteVip) {
        double frete = 0.0;
        if (!clienteVip && subtotal < LIMITE_FRETE_GRATIS) {
            if (pesoKg <= 5.0) {
                frete = FRETE_ATE_CINCO_QUILOS;
            } else {
                frete = FRETE_ACIMA_CINCO_QUILOS;
            }
        }
        return frete;
    }

    private double calcularDesconto(double subtotal, FormaPagamento formaPagamento) {
        double desconto = 0.0;
        if (formaPagamento == FormaPagamento.PIX) {
            desconto = subtotal * DESCONTO_PIX;
        } else if (formaPagamento == FormaPagamento.BOLETO) {
            desconto = subtotal * DESCONTO_BOLETO;
        }
        return desconto;
    }

    private void validarParametros(double subtotal, double pesoKg, FormaPagamento formaPagamento, int parcelas) {
        if (subtotal <= 0) {
            throw new IllegalArgumentException("O subtotal do pedido deve ser maior que zero.");
        }
        if (pesoKg <= 0) {
            throw new IllegalArgumentException("O peso do pedido deve ser maior que zero.");
        }
        if (formaPagamento == null) {
            throw new IllegalArgumentException("A forma de pagamento é obrigatória.");
        }
        if (parcelas < 1 || parcelas > 12) {
            throw new RegraNegocioException("O número de parcelas deve estar entre 1 e 12.");
        }
        if (formaPagamento != FormaPagamento.CARTAO_PARCELADO && parcelas > 1) {
            throw new RegraNegocioException(" Pagamentos à vista (PIX, BOLETO, CARTAO_AVISTA) só aceitam 1 parcela.");
        }
    }

}
