package com.ada.aulas.aula03;

/**
 * Representa o corpo padronizado de erro retornado pela API REST.
 */
public record ApiErroResponse(int status, String erro) {
}
