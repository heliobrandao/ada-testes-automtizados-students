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

    public ResumoCheckout calcularCheckout(
            double subtotal,
            double pesoKg,
            boolean clienteVip,
            FormaPagamento formaPagamento,
            int parcelas
    ) {
        if (subtotal <= 0 || pesoKg <= 0 || formaPagamento == null) {
            throw new IllegalArgumentException("Parâmetros inválidos");
        }
        if (parcelas < 1 || parcelas > 12 || (formaPagamento != FormaPagamento.CARTAO_PARCELADO && parcelas > 1)) {
            throw new RegraNegocioException("Parcelamento inválido");
        }

        double desconto = 0.0;
        if (formaPagamento == FormaPagamento.PIX) {
            desconto = subtotal * 0.10;
        } else if (formaPagamento == FormaPagamento.BOLETO) {
            desconto = subtotal * 0.05;
        }

        double frete = 0.0;
        if (!clienteVip && subtotal < 500.0) {
            if (pesoKg <= 5.0) {
                frete = 20.0;
            } else {
                frete = 40.0;
            }
        }

        double juros = 0.0;
        if (formaPagamento == FormaPagamento.CARTAO_PARCELADO && parcelas > 6) {
            juros = subtotal * 0.05;
        }

        double valorFinal = subtotal - desconto + frete + juros;
        return new ResumoCheckout(subtotal, desconto, frete, juros, valorFinal, parcelas, valorFinal / parcelas);
    }


}
