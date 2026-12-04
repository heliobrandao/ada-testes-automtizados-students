package com.ada.aulas.aula04;

import com.ada.aulas.aula02.RecursoNaoEncontradoException;
import org.springframework.stereotype.Service;

@Service
public class CupomDescontoService {

    private CupomRepository cupomRepository;

    public CupomDescontoService(CupomRepository cupomRepository) {
        this.cupomRepository = cupomRepository;
    }

    public double aplicarCupom(String codigoCupom, double valorCompra) {

        if (codigoCupom == null || codigoCupom.isBlank()) {
            throw new IllegalArgumentException("O código do cupom é obrigatório.");
        }

        if (valorCompra <= 0) {
            throw new IllegalArgumentException("O valor da compra deve ser maior que zero.");
        }

        String codigoNormalizado = codigoCupom.trim().toUpperCase();

        Cupom cupom = cupomRepository.findByCodigo(codigoNormalizado)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cupom não encontrado."));



        return 0;
    }

}
