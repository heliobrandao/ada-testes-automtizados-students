package com.ada.aulas.aula03;

import com.ada.aulas.aula02.Pedido;
import com.ada.aulas.aula02.PedidoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Camada de controle REST para operações de Pedido (utilizada nos exercícios práticos dos alunos).
 */
@RestController
@RequestMapping("/pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @PostMapping
    public ResponseEntity<Pedido> criarPedido(@RequestBody CriarPedidoRequest request) {
        Pedido criado = pedidoService.criarPedido(
                request.emailCliente(),
                request.produtoId(),
                request.quantidade()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(criado);
    }

    @PatchMapping("/{id}/cancelamento")
    public ResponseEntity<Pedido> cancelarPedido(@PathVariable Long id) {
        Pedido cancelado = pedidoService.cancelarPedido(id);
        return ResponseEntity.ok(cancelado);
    }
}
