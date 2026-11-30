package com.ada.aulas.aula03;

import com.ada.aulas.aula02.Produto;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.lang.NonNull;

public record ProdutoRequest(
        @NotEmpty
        String nome,
        @NotEmpty
        String sku,
        @NonNull @Min(value = 0)
        Double preco,
        @NotNull @Min(value = 0)
        Integer quantidadeEstoque,
        @NotNull
        Boolean status
) {

    public Produto toEntity() {
        return new Produto(
                null,
                nome(),
                sku(),
                preco(),
                quantidadeEstoque(),
                status()
        );
    }
}
