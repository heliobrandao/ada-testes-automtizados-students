package com.ada.aulas.aula03;

/**
 * DTO de entrada para criação de um novo pedido via API REST.
 */
public record CriarPedidoRequest(String emailCliente, Long produtoId, int quantidade) {
}
