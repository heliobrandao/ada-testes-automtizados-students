package com.ada.aulas.aula03;

import com.ada.aulas.aula02.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Gabarito completo dos exercícios práticos da Aula 03 para {@link PedidoController}.
 */
@WebMvcTest(PedidoController.class)
@DisplayName("Aula 03 - Testes da Camada de Controle (PedidoController - Gabarito)")
class PedidoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PedidoService pedidoService;

    @Test
    @DisplayName("POST /pedidos - Deve criar pedido e retornar 201 Created com dados do pedido confirmado")
    void deveCriarPedidoERetornar201() throws Exception {

    }

    @Test
    @DisplayName("POST /pedidos - Deve retornar 404 Not Found quando o produto do pedido não existir")
    void deveRetornar404QuandoProdutoDoPedidoNaoExistir() throws Exception {
        // Arrange
        CriarPedidoRequest request = new CriarPedidoRequest("cliente@ada.tech", 99L, 1);
        when(pedidoService.criarPedido("cliente@ada.tech", 99L, 1))
                .thenThrow(new RecursoNaoEncontradoException("Produto não encontrado com ID: 99"));

        // Act & Assert
        mockMvc.perform(post("/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.erro").value("Produto não encontrado com ID: 99"));
    }

    @Test
    @DisplayName("POST /pedidos - Deve retornar 422 Unprocessable Entity quando houver falta de estoque")
    void deveRetornar422QuandoEstoqueForInsuficiente() throws Exception {

    }

    @Test
    @DisplayName("POST /pedidos - Deve retornar 400 Bad Request quando a quantidade ou e-mail forem inválidos")
    void deveRetornar400QuandoQuantidadeForInvalida() throws Exception {
        // Arrange
        CriarPedidoRequest request = new CriarPedidoRequest("", 1L, 0);
        when(pedidoService.criarPedido("", 1L, 0))
                .thenThrow(new IllegalArgumentException("O e-mail do cliente é obrigatório."));

        // Act & Assert
        mockMvc.perform(post("/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erro").value("O e-mail do cliente é obrigatório."));
    }

    @Test
    @DisplayName("PATCH /pedidos/{id}/cancelamento - Deve retornar 200 OK e o pedido com status CANCELADO")
    void deveCancelarPedidoERetornar200() throws Exception {

    }

    @Test
    @DisplayName("PATCH /pedidos/{id}/cancelamento - Deve retornar 422 Unprocessable Entity ao cancelar pedido já enviado")
    void deveRetornar422AoCancelarPedidoJaEnviado() throws Exception {
        // Arrange
        when(pedidoService.cancelarPedido(51L))
                .thenThrow(new RegraNegocioException("Não é possível cancelar um pedido que já foi enviado."));

        // Act & Assert
        mockMvc.perform(patch("/pedidos/{id}/cancelamento", 51L)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.erro").value("Não é possível cancelar um pedido que já foi enviado."));
    }
}
