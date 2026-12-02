package com.ada.aulas.aula04;

import com.ada.aulas.aula02.RecursoNaoEncontradoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Aula 04 - TDD: Especificação Executável do CupomDescontoService")
public class CupomDescontoServiceTest {

    @Mock
    private CupomRepository cupomRepository;

    @InjectMocks
    private CupomDescontoService cupomDescontoService;


    @Test
    @DisplayName("RN01 - Deve lançar IllegalArgumentException quando código do cupom for vazio ou valor da compra <= 0")
    void deveValidarEntradasObrigatorias() {

        assertThrows(
                IllegalArgumentException.class,
                () -> cupomDescontoService.aplicarCupom("   ", 200.0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> cupomDescontoService.aplicarCupom("ADA010", 0)
        );

        verifyNoInteractions(cupomRepository);

    }

    @Test
    @DisplayName("RN02 - Deve normalizar o código (trim + uppercase) e lançar RecursoNaoEncontradoException se não existir")
    void deveLancarExcecaoQuandoCupomNaoExistir() {
        // arrange
        when(cupomRepository.findByCodigo("BLACKFRIDAY")).thenReturn(Optional.empty());

        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> cupomDescontoService.aplicarCupom("  blackfriday  ", 200.0)
        );

        verify(cupomRepository).findByCodigo("BLACKFRIDAY");

    }


}
