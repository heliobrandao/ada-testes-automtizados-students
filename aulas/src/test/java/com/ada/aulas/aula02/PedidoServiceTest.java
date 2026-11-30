package com.ada.aulas.aula02;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Gabarito completo dos exercícios práticos da Aula 02 para {@link PedidoService}.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Aula 02 - Testes Unitários do PedidoService (Gabarito dos Exercícios)")
class PedidoServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private NotificacaoService notificacaoService;

    @InjectMocks
    private PedidoService pedidoService;

    @Test
    @DisplayName("Deve criar pedido confirmado, abater estoque e enviar e-mail de confirmação")
    void deveCriarPedidoComSucesso() {
        // 1. Arrange
        Produto produto = new Produto(1L, "Cadeira Ergonômica", "CAD-01", 1000.0, 10, true);
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto));

        // Simulamos o comportamento do save() retornando o próprio pedido com ID preenchido
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(invocation -> {
            Pedido p = invocation.getArgument(0);
            p.setId(100L);
            return p;
        });

        // 2. Act
        Pedido pedidoCriado = pedidoService.criarPedido("cliente@ada.tech", 1L, 2);

        // 3. Assert
        assertEquals(100L, pedidoCriado.getId());
        assertEquals(2000.0, pedidoCriado.getValorTotal(), 0.001);
        assertEquals(StatusPedido.CONFIRMADO, pedidoCriado.getStatus());
        assertEquals(8, produto.getQuantidadeEstoque());

        // Verificamos se o estoque foi salvo, se o pedido foi salvo e se o e-mail foi disparado
        ArgumentCaptor<Pedido> pedidoCaptor = ArgumentCaptor.forClass(Pedido.class);
        verify(produtoRepository).save(produto);
        verify(pedidoRepository).save(pedidoCaptor.capture());
        verify(notificacaoService).enviarConfirmacaoPedido("cliente@ada.tech", pedidoCriado);

        assertEquals("cliente@ada.tech", pedidoCaptor.getValue().getEmailCliente());
    }

    @Test
    @DisplayName("Deve lançar RecursoNaoEncontradoException quando o produto do pedido não existir")
    void deveLancarExcecaoQuandoProdutoNaoExistir() {
        // Arrange
        when(produtoRepository.findById(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> pedidoService.criarPedido("cliente@ada.tech", 99L, 1)
        );

        verifyNoInteractions(pedidoRepository);
        verifyNoInteractions(notificacaoService);
    }

    @Test
    @DisplayName("Deve lançar RegraNegocioException quando o produto estiver inativo e não deve salvar nem notificar")
    void deveLancarExcecaoQuandoProdutoEstiverInativo() {
        // Arrange
        Produto produtoInativo = new Produto(2L, "Monitor Antigo", "MON-OLD", 500.0, 5, false);
        when(produtoRepository.findById(2L)).thenReturn(Optional.of(produtoInativo));

        // Act & Assert
        assertThrows(
                RegraNegocioException.class,
                () -> pedidoService.criarPedido("cliente@ada.tech", 2L, 1)
        );

        verify(produtoRepository, never()).save(any());
        verifyNoInteractions(pedidoRepository);
        verifyNoInteractions(notificacaoService);
    }

    @Test
    @DisplayName("Deve lançar RegraNegocioException quando o estoque for insuficiente e não deve enviar e-mail")
    void deveLancarExcecaoQuandoEstoqueForInsuficiente() {
        // Arrange
        Produto produtoSemEstoqueSuficiente = new Produto(3L, "Placa de Vídeo", "GPU-01", 3500.0, 1, true);
        when(produtoRepository.findById(3L)).thenReturn(Optional.of(produtoSemEstoqueSuficiente));

        // Act & Assert
        assertThrows(
                RegraNegocioException.class,
                () -> pedidoService.criarPedido("cliente@ada.tech", 3L, 2)
        );

        assertEquals(1, produtoSemEstoqueSuficiente.getQuantidadeEstoque());
        verify(produtoRepository, never()).save(any());
        verifyNoInteractions(pedidoRepository);
        verifyNoInteractions(notificacaoService);
    }

    @Test
    @DisplayName("Deve cancelar um pedido confirmado, devolver os itens ao estoque e enviar notificação de cancelamento")
    void deveCancelarPedidoConfirmadoEDevolverEstoque() {
        // Arrange
        Produto produto = new Produto(1L, "Cadeira Ergonômica", "CAD-01", 1000.0, 8, true);
        Pedido pedidoConfirmado = new Pedido(50L, "cliente@ada.tech", produto, 2, 2000.0, StatusPedido.CONFIRMADO);

        when(pedidoRepository.findById(50L)).thenReturn(Optional.of(pedidoConfirmado));
        when(pedidoRepository.save(pedidoConfirmado)).thenReturn(pedidoConfirmado);

        // Act
        Pedido resultado = pedidoService.cancelarPedido(50L);

        // Assert
        assertEquals(StatusPedido.CANCELADO, resultado.getStatus());
        assertEquals(10, produto.getQuantidadeEstoque()); // 8 + 2 devolvidos = 10

        verify(produtoRepository).save(produto);
        verify(pedidoRepository).save(pedidoConfirmado);
        verify(notificacaoService).enviarCancelamentoPedido("cliente@ada.tech", pedidoConfirmado);
    }

    @Test
    @DisplayName("Deve lançar RegraNegocioException ao tentar cancelar um pedido que já foi enviado")
    void naoDeveCancelarPedidoJaEnviado() {
        // Arrange
        Produto produto = new Produto(1L, "Cadeira Ergonômica", "CAD-01", 1000.0, 8, true);
        Pedido pedidoEnviado = new Pedido(51L, "cliente@ada.tech", produto, 2, 2000.0, StatusPedido.ENVIADO);

        when(pedidoRepository.findById(51L)).thenReturn(Optional.of(pedidoEnviado));

        // Act & Assert
        assertThrows(
                RegraNegocioException.class,
                () -> pedidoService.cancelarPedido(51L)
        );

        assertEquals(8, produto.getQuantidadeEstoque());
        verify(produtoRepository, never()).save(any());
        verify(pedidoRepository, never()).save(any());
        verifyNoInteractions(notificacaoService);
    }
}
