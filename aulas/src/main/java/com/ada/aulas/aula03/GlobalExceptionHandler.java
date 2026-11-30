package com.ada.aulas.aula03;

import com.ada.aulas.aula02.RecursoNaoEncontradoException;
import com.ada.aulas.aula02.RegraNegocioException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Traduz exceções de domínio em respostas HTTP padronizadas para os clientes da API.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ApiErroResponse> tratarRecursoNaoEncontrado(RecursoNaoEncontradoException ex) {
        ApiErroResponse erro = new ApiErroResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(erro);
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ApiErroResponse> tratarRegraNegocio(RegraNegocioException ex) {
        ApiErroResponse erro = new ApiErroResponse(HttpStatus.UNPROCESSABLE_ENTITY.value(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(erro);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErroResponse> tratarArgumentoInvalido(IllegalArgumentException ex) {
        ApiErroResponse erro = new ApiErroResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(erro);
    }
}
