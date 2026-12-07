package com.ada.aulas.aula06;

import com.ada.aulas.aula02.PedidoRepository;
import com.ada.aulas.aula02.Produto;
import com.ada.aulas.aula02.ProdutoRepository;
import com.ada.aulas.aula03.BaixaEstoqueRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Suíte de Testes de Integração para o fluxo completo de Produto
 *
 * <p>Diferente das Aulas 02 e 03, aqui NÃO usamos Mocks para o Service ou Repository:
 * a requisição HTTP passa pelo {@code ProdutoController -> ProdutoService -> ProdutoRepository -> Banco H2} reais!
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Aula 06 - Testes de Integração de Produto (Controller + Service + JPA + H2)")
class ProdutoIntegrationTest {



    @BeforeEach
    void limparBancoDeDados() {
        // Garante isolamento total entre os testes limpando as tabelas antes de cada @Test

    }

    @Test
    @DisplayName("Deve cadastrar produto via POST /produtos e persistir o registro de verdade no banco H2")
    void deveCadastrarProdutoEPersistirNoBancoH2() throws Exception {
        // 1. Arrange

        // 2. Act (Dispara o POST real passando por todas as camadas)

        // 3. Assert no Banco de Dados (Prova que o registro realmente foi gravado no H2!)
    }

    @Test
    @DisplayName("Deve impedir o cadastro de dois produtos com o mesmo SKU no banco H2 (retornando 422)")
    void deveImpedirCadastroDeSkuDuplicadoNoBancoReal() throws Exception {
        // 1. Arrange: Salva o primeiro produto diretamente no banco H2

        // 2. Act & 3. Assert

        // Assert no Banco de Dados, Continua a existir apenas 1 produto na tabela!
    }

    @Test
    @DisplayName("Deve buscar um produto previamente salvo no H2 via GET /produtos/{id}")
    void deveBuscarProdutoSalvoNoBancoViaGet() throws Exception {
        // Arrange

        // Act & Assert
    }

    @Test
    @DisplayName("Deve atualizar o saldo de estoque no banco H2 ao chamar PATCH /produtos/{id}/estoque")
    void deveBaixarEstoqueNoBancoH2ViaPatch() throws Exception {
        // Arrange

        // Act

        // Assert diretamente no banco H2
    }
}
