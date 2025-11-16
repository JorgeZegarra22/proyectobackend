package com.grupo8.petshop;

import com.grupo8.petshop.controller.VarianteController;
import com.grupo8.petshop.dto.utils.UsuarioFrecuenteDTO;
import com.grupo8.petshop.dto.utils.VarianteConDemandaDTO;
import com.grupo8.petshop.service.IVarianteService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VarianteControllerTest {

    @Mock
    private IVarianteService varianteService;

    @InjectMocks
    private VarianteController varianteController;

    @Test
    void obtenerVariantesConBajoStockYDemanda_deberiaRetornarListaCuandoHayResultados() {
        // Arrange
        List<UsuarioFrecuenteDTO> usuariosFrecuentes = List.of(
                new UsuarioFrecuenteDTO(
                        1L,                    // Long id
                        "Cliente Frecuente",   // String nombre
                        5,                     // int frecuencia
                        LocalDate.now(),       // LocalDate primeraCompra
                        LocalDate.now()        // LocalDate ultimaCompra
                )
        );

        List<VarianteConDemandaDTO> mockResultados = List.of(
                new VarianteConDemandaDTO(
                        1L,                  // varianteId
                        "Producto A",        // nombre
                        5,                   // stockUtil
                        2,                   // stockVencido
                        10,                  // stockMinimo
                        false,               // sinLotes
                        15,                  // cantidadRecurrenteSugerida
                        LocalDate.now().plusDays(7), // fechaProximaRecompra
                        usuariosFrecuentes   // usuariosFrecuentes
                )
        );

        when(varianteService.obtenerVariantesConBajoStockYDemanda()).thenReturn(mockResultados);

        ResponseEntity<List<VarianteConDemandaDTO>> response =
                varianteController.obtenerVariantesConBajoStockYDemanda();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
        assertEquals("Producto A", response.getBody().get(0).getNombre());
        assertEquals(1, response.getBody().get(0).getUsuariosFrecuentes().size());
        verify(varianteService, times(1)).obtenerVariantesConBajoStockYDemanda();
    }
}