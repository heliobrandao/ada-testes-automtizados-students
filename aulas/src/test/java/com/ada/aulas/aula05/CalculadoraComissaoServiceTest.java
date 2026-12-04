package com.ada.aulas.aula05;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;


@DisplayName("Aula 05 - Red -> Green -> Refactor: CalculadoraComissaoService (Gabarito)")
class CalculadoraComissaoServiceTest {

    private CalculadoraComissaoService calculadora;

    @BeforeEach
    void setUp() {
        calculadora = new CalculadoraComissaoService();
    }

    @Test
    @DisplayName("Deve calcular comissão base corretamente para cada nível de vendedor (3%, 5%, 7% e 10%)")
    void deveCalcularComissaoBasePorNivel() {
        VendaMensal vendaJunior = new VendaMensal("Ana", NivelVendedor.JUNIOR, 10_000.0, false, 0);
        VendaMensal vendaPleno = new VendaMensal("Bruno", NivelVendedor.PLENO, 10_000.0, false, 0);
        VendaMensal vendaSenior = new VendaMensal("Carla", NivelVendedor.SENIOR, 10_000.0, false, 0);
        VendaMensal vendaEspecialista = new VendaMensal("Diego", NivelVendedor.ESPECIALISTA, 10_000.0, false, 0);

        assertEquals(300.0, calculadora.calcularComissao(vendaJunior), 0.001);
        assertEquals(500.0, calculadora.calcularComissao(vendaPleno), 0.001);
        assertEquals(700.0, calculadora.calcularComissao(vendaSenior), 0.001);
        assertEquals(1000.0, calculadora.calcularComissao(vendaEspecialista), 0.001);
    }

    @Test
    @DisplayName("Exercício 1 (Bugfix via TDD) - Deve conceder bônus de R$ 500 quando bater meta da equipe e vender EXATAMENTE R$ 10.000,00")
    void deveConcederBonusEquipeNoLimiteExatoDeDezMilReais() {

    }

    @Test
    @DisplayName("Não deve conceder bônus de equipe se o vendedor vendeu menos de R$ 10.000,00 mesmo com meta batida")
    void naoDeveConcederBonusEquipeAbaixoDeDezMilReais() {

    }

    @Test
    @DisplayName("Deve somar +2% de alta performance quando o total vendido atingir ou superar R$ 50.000,00")
    void deveAdicionarDoisPorCentoDeAltaPerformanceAcimaDeCinquentaMil() {

    }

    @Test
    @DisplayName("Exercício 2 (Nova Regra via TDD) - Deve aplicar penalidade de 10% quando houver mais de 5 devoluções no mês")
    void deveAplicarPenalidadeDeDezPorCentoQuandoUltrapassarCincoDevolucoes() {

    }

    @Test
    @DisplayName("Não deve aplicar penalidade quando o vendedor tiver até 5 devoluções no mês (limite exato)")
    void naoDeveAplicarPenalidadeComExatamenteCincoDevolucoes() {

    }

    @Test
    @DisplayName("Deve lançar IllegalArgumentException para vendas ou devoluções negativas")
    void deveRejeitarValoresNegativos() {

    }
}
