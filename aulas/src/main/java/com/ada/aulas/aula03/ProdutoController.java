package com.ada.aulas.aula03;

import com.ada.aulas.aula02.Produto;
import com.ada.aulas.aula02.ProdutoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * Camada de controle REST para operações de Produto (utilizada no Live Coding do professor).
 */
@RestController
@RequestMapping("/produtos")
public class ProdutoController {

    private final ProdutoService produtoService;

    public ProdutoController(ProdutoService produtoService) {
        this.produtoService = produtoService;
    }

    @PostMapping
    public ResponseEntity<Produto> cadastrar(@RequestBody @Valid ProdutoRequest produtoRequest) {
        Produto produto = produtoRequest.toEntity();
        Produto salvo = produtoService.cadastrar(produto);
        // Dica para o live coding: mostre o que acontece se retornarmos ResponseEntity.ok(salvo) (200)
        // quando o contrato REST exige 201 Created — o teste status().isCreated() falha na hora!
        return ResponseEntity.status(HttpStatus.CREATED).body(salvo);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Produto> buscarPorId(@PathVariable Long id) {
        Produto produto = produtoService.buscarPorId(id);
        return ResponseEntity.ok(produto);
    }

    @PatchMapping("/{id}/estoque")
    public ResponseEntity<Produto> baixarEstoque(
            @PathVariable Long id,
            @RequestBody BaixaEstoqueRequest request
    ) {
        Produto atualizado = produtoService.baixarEstoque(id, request.quantidade());
        return ResponseEntity.ok(atualizado);
    }
}
