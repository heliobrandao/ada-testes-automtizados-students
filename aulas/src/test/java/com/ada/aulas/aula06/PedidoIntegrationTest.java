package com.ada.aulas.aula06;

import com.ada.aulas.aula02.*;
import com.ada.aulas.aula03.CriarPedidoRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * <p>Demonstra a arquitetura híbrida clássica de mercado:
 * Controller + Service + Repositories + Banco H2 são 100% REAIS, enquanto o serviço de notificação externo
 * ({@link NotificacaoService}) é monitorado com {@code @MockitoBean}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Aula 06 - Testes de Integração de Pedido (Gabarito dos Exercícios)")
class PedidoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @MockitoBean
    private NotificacaoService notificacaoService;

    @BeforeEach
    void limparBancoDeDados() {
        pedidoRepository.deleteAll();
        produtoRepository.deleteAll();
    }

    @Test
    @DisplayName("Exercício 1 - Deve criar pedido via POST /pedidos, gravar no H2 e abater o estoque real do produto")
    void deveCriarPedidoCompletoEPersistirBaixaDeEstoqueNoH2() throws Exception {
        // 1. Arrange: Cadastra produto real no banco H2 com estoque = 10 e preço = 1500.0


        // 2. Act: Envia requisição HTTP POST /pedidos


        // 3. Assert no Banco H2 e no Gateway de Notificação

    }

    @Test
    @DisplayName("Exercício 2 - Não deve gravar pedido nem alterar estoque no H2 quando o saldo for insuficiente (422)")
    void naoDevePersistirPedidoNemAlterarEstoqueQuandoSaldoInsuficiente() throws Exception {
        // Arrange: Produto com apenas 2 unidades no banco H2


        // Act


        // Assert no Banco H2: NENHUM pedido criado e estoque intacto em 2 unidades!

    }

    @Test
    @DisplayName("Exercício 3 - Deve cancelar pedido via PATCH /pedidos/{id}/cancelamento e devolver os itens ao estoque no H2")
    void deveCancelarPedidoEDevolverEstoqueNoBancoH2() throws Exception {
        // Arrange: Produto com 7 unidades em estoque e um Pedido CONFIRMADO de 3 unidades no banco H2


        // Act: Cancela o pedido via HTTP PATCH


        // Assert no Banco H2: Pedido atualizado para CANCELADO e estoque do produto restaurado para 10 (7 + 3)!

    }
}
