package com.ada.aulas.aula03;

import com.ada.aulas.aula02.Produto;
import com.ada.aulas.aula02.ProdutoService;
import com.ada.aulas.aula02.RegraNegocioException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Suíte de testes unitários da camada de controle para {@link ProdutoController} (Live Coding do Professor).
 *
 * <p>Utiliza {@code @WebMvcTest} para subir apenas a fatia Web (Controller, Jackson, ExceptionHandler)
 * e {@code @MockitoBean} para substituir o {@link ProdutoService} por um Mock no contexto de teste.
 */
@WebMvcTest(ProdutoController.class)
@DisplayName("Aula 03 - Testes da Camada de Controle (ProdutoController)")
class ProdutoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProdutoService produtoService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("POST /produtos - Deve retornar 201 Created e o JSON do produto cadastrado")
    void deveCadastrarProdutoERetornar201() throws Exception {
        // 1 - Arrange
        ProdutoRequest entrada = new ProdutoRequest("Notebook", "NOT-001", 4500.0, 10, true);
        Produto salvo = new Produto(1L, "Notebook", "NOT-001", 4500.0, 10, true);


        when(produtoService.cadastrar(any(Produto.class))).thenReturn(salvo);

        mockMvc.perform(
                        // 2 - Act
                        post("/produtos")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(entrada)))
                // 3 - Assert
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.nome").value("Notebook"))
                .andExpect(jsonPath("$.sku").value("NOT-001"))
                .andExpect(jsonPath("$.preco").value(4500.0))
                .andExpect(jsonPath("$.quantidadeEstoque").value(10))
                .andExpect(jsonPath("$.ativo").value(true));

        verify(produtoService).cadastrar(any(Produto.class));
    }

    @Test
    @DisplayName("POST /produtos - Deve retornar 422 Unprocessable Entity quando o SKU já existir")
    void deveRetornar422QuandoSkuJaExistir() throws Exception {

        // 1 - Arrange
        ProdutoRequest invalido = new ProdutoRequest("Notebook", "NOT-001", 4500.0, 10, true);
        when(produtoService.cadastrar(any(Produto.class))).
                thenThrow(new RegraNegocioException("Já existe um produto cadastrado com o SKU: NOT-001"));

        mockMvc.perform(
                // 2 - Act
                post("/produtos")
                       .contentType(MediaType.APPLICATION_JSON)
                       .content(objectMapper.writeValueAsString(invalido)))
                // 3 - Assert
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.erro").value("Já existe um produto cadastrado com o SKU: NOT-001"));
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
