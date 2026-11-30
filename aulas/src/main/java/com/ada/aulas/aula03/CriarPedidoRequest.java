package com.ada.aulas.aula03;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO de entrada para criação de um novo pedido via API REST.
 */
public record CriarPedidoRequest(String emailCliente, Long produtoId, int quantidade) {
}
