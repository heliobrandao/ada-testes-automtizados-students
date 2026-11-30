package com.ada.aulas.aula03;

import com.ada.aulas.aula02.ProdutoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;

/**
 * Suíte de testes unitários da camada de controle para {@link ProdutoController} (Live Coding do Professor).
 *
 * <p>Utiliza {@code @WebMvcTest} para subir apenas a fatia Web (Controller, Jackson, ExceptionHandler)
 * e {@code @MockitoBean} para substituir o {@link ProdutoService} por um Mock no contexto de teste.
 */
@WebMvcTest(ProdutoController.class)
@DisplayName("Aula 03 - Testes da Camada de Controle (ProdutoController)")
class ProdutoControllerTest {


    @Test
    @DisplayName("POST /produtos - Deve retornar 201 Created e o JSON do produto cadastrado")
    void deveCadastrarProdutoERetornar201() throws Exception {

    }

    @Test
    @DisplayName("POST /produtos - Deve retornar 422 Unprocessable Entity quando o SKU já existir")
    void deveRetornar422QuandoSkuJaExistir() throws Exception {

    }

    @Test
    @DisplayName("POST /produtos - Deve retornar 400 Bad Request quando dados forem inválidos")
    void deveRetornar400QuandoDadosForemInvalidos() throws Exception {

    }

    @Test
    @DisplayName("GET /produtos/{id} - Deve retornar 200 OK e os dados do produto quando existir")
    void deveBuscarProdutoPorIdERetornar200() throws Exception {

    }

    @Test
    @DisplayName("GET /produtos/{id} - Deve retornar 404 Not Found quando o produto não existir")
    void deveRetornar404QuandoProdutoNaoExistir() throws Exception {

    }

    @Test
    @DisplayName("PATCH /produtos/{id}/estoque - Deve retornar 200 OK com o estoque atualizado")
    void deveBaixarEstoqueERetornar200() throws Exception {

    }
}
