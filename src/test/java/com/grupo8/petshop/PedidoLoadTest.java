package com.grupo8.petshop;

import com.grupo8.petshop.controller.PedidoController;
import com.grupo8.petshop.dto.entidades.PedidoHistorialDTO;
import com.grupo8.petshop.service.IPedidoService;
import com.grupo8.petshop.util.EstadoPedido;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

public class PedidoLoadTest {

    @Mock
    private IPedidoService pedidoService;

    @InjectMocks
    private PedidoController pedidoController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testCargaHistorialCompleto() {
        // Simular 1000 pedidos
        List<PedidoHistorialDTO> pedidosMock = IntStream.range(0, 1000)
                .mapToObj(i -> {
                    PedidoHistorialDTO dto = new PedidoHistorialDTO();
                    dto.setPedidoId((long) i);
                    return dto;
                })
                .collect(Collectors.toList());

        when(pedidoService.obtenerHistorialCompleto(any(Long.class))).thenReturn(pedidosMock);

        long startTime = System.currentTimeMillis();
        ResponseEntity<List<PedidoHistorialDTO>> response = pedidoController.obtenerHistorialCompleto(1L);
        long endTime = System.currentTimeMillis();

        assertEquals(1000, response.getBody().size());
        assertTrue((endTime - startTime) < 1000, "La respuesta tardó más de 1 segundo");
    }

    @Test
    void testCargaFiltradoComplejo() {
        // Configurar mock para prueba de filtrado
        List<PedidoHistorialDTO> pedidosMock = IntStream.range(0, 500)
                .mapToObj(i -> {
                    PedidoHistorialDTO dto = new PedidoHistorialDTO();
                    dto.setPedidoId((long) i);
                    dto.setEstadoPedido(i % 2 == 0 ? EstadoPedido.COMPLETADO : EstadoPedido.PENDIENTE);
                    dto.setFechaRegistro(LocalDateTime.now().minusDays(i % 30));
                    return dto;
                })
                .collect(Collectors.toList());

        when(pedidoService.filtrarPedidos(any(Long.class), any(), any(), any()))
                .thenAnswer(invocation -> {
                    EstadoPedido estado = invocation.getArgument(1);
                    LocalDateTime desde = invocation.getArgument(2);
                    LocalDateTime hasta = invocation.getArgument(3);

                    return pedidosMock.stream()
                            .filter(p -> estado == null || p.getEstadoPedido() == estado)
                            .filter(p -> desde == null || !p.getFechaRegistro().isBefore(desde))
                            .filter(p -> hasta == null || !p.getFechaRegistro().isAfter(hasta))
                            .collect(Collectors.toList());
                });

        long startTime = System.currentTimeMillis();
        ResponseEntity<List<PedidoHistorialDTO>> response = pedidoController.filtrarHistorial(
                1L,
                EstadoPedido.COMPLETADO,
                LocalDateTime.now().minusDays(15),
                LocalDateTime.now());
        long endTime = System.currentTimeMillis();

        assertTrue(response.getBody().size() > 0);
        assertTrue((endTime - startTime) < 800, "El filtrado tardó más de 800ms");
    }
}
