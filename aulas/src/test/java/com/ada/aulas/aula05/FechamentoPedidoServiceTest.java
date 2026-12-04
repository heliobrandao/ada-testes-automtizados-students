package com.ada.aulas.aula05;

import com.ada.aulas.aula02.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Suíte de testes do {@link FechamentoPedidoService}
 */
@DisplayName("Aula 05 - Ciclo Red -> Green -> Refactor (FechamentoPedidoService)")
class FechamentoPedidoServiceTest {

    private FechamentoPedidoService checkoutService;

    @BeforeEach
    void setUp() {
        checkoutService = new FechamentoPedidoService();
    }

    @Test
    @DisplayName("Ciclo 1 - Deve aplicar 10% de desconto no PIX e cobrar R$ 20 de frete para pedido até 5kg abaixo de R$ 500")
    void deveCalcularCheckoutNoPixComFretePadrao() {
        // Subtotal: 200.0 | Desconto PIX (10%): 20.0 | Frete (3kg): 20.0 | Final: 200.0
    }

    @Test
    @DisplayName("Ciclo 2 - Deve aplicar 5% de desconto no Boleto e cobrar R$ 40 de frete para pedido acima de 5kg")
    void deveCalcularCheckoutNoBoletoComFretePesado() {

    }

    @Test
    @DisplayName("Ciclo 3 - Deve conceder frete grátis para compras a partir de R$ 500,00 ou para clientes VIP")
    void deveConcederFreteGratisParaComprasAcimaDeQuinhentosOuVip() {

    }

    @Test
    @DisplayName("Ciclo 4 - Deve permitir parcelamento no cartão em até 6x sem juros")
    void deveParcelarEmAteSeisVezesSemJuros() {

    }

    @Test
    @DisplayName("Ciclo 5 - Deve aplicar 5% de juros no cartão parcelado de 7x até 12x")
    void deveAplicarCincoPorCentoDeJurosNoParcelamentoAcimaDeSeisVezes() {

    }

    @Test
    @DisplayName("Ciclo 6 - Deve recusar mais de 1 parcela em pagamentos à vista ou parcelamento acima de 12x")
    void deveRecusarParcelamentoInvalido() {

    }
}
