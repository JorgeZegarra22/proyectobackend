package com.grupo8.petshop;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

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
import java.util.Arrays;
import java.util.List;

class PedidoControllerTest {

    @Mock
    private IPedidoService pedidoService;

    @InjectMocks
    private PedidoController pedidoController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void obtenerHistorialCompleto_DeberiaRetornarListaPedidos() {

        Long usuarioId = 1L;
        PedidoHistorialDTO pedido1 = new PedidoHistorialDTO();
        PedidoHistorialDTO pedido2 = new PedidoHistorialDTO();
        List<PedidoHistorialDTO> expected = Arrays.asList(pedido1, pedido2);
        when(pedidoService.obtenerHistorialCompleto(usuarioId)).thenReturn(expected);
        ResponseEntity<List<PedidoHistorialDTO>> response = pedidoController.obtenerHistorialCompleto(usuarioId);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals(expected, response.getBody());
        verify(pedidoService, times(1)).obtenerHistorialCompleto(usuarioId);
    }

    @Test
    void filtrarHistorial_SinFiltros_DeberiaRetornarTodos() {
        // Arrange
        Long usuarioId = 1L;
        PedidoHistorialDTO pedido = new PedidoHistorialDTO();
        List<PedidoHistorialDTO> expected = List.of(pedido);

        when(pedidoService.filtrarPedidos(usuarioId, null, null, null)).thenReturn(expected);

        // Act
        ResponseEntity<List<PedidoHistorialDTO>> response = pedidoController.filtrarHistorial(
                usuarioId, null, null, null);

        // Assert
        assertEquals(200, response.getStatusCodeValue());
        assertEquals(expected, response.getBody());
    }

    @Test
    void filtrarHistorial_ConEstado_DeberiaFiltrarPorEstado() {
        Long usuarioId = 1L;
        EstadoPedido estado = EstadoPedido.COMPLETADO;
        PedidoHistorialDTO pedido = new PedidoHistorialDTO();
        pedido.setEstadoPedido(estado);
        List<PedidoHistorialDTO> expected = List.of(pedido);

        when(pedidoService.filtrarPedidos(usuarioId, estado, null, null)).thenReturn(expected);
        ResponseEntity<List<PedidoHistorialDTO>> response = pedidoController.filtrarHistorial(
                usuarioId, estado, null, null);
        assertEquals(1, response.getBody().size());
        assertEquals(estado, response.getBody().get(0).getEstadoPedido());
    }

    @Test
    void filtrarHistorial_ConFechas_DeberiaFiltrarPorRango() {
        Long usuarioId = 1L;
        LocalDateTime desde = LocalDateTime.now().minusDays(7);
        LocalDateTime hasta = LocalDateTime.now();
        PedidoHistorialDTO pedido = new PedidoHistorialDTO();
        pedido.setFechaRegistro(LocalDateTime.now().minusDays(3));
        List<PedidoHistorialDTO> expected = List.of(pedido);

        when(pedidoService.filtrarPedidos(usuarioId, null, desde, hasta)).thenReturn(expected);
        ResponseEntity<List<PedidoHistorialDTO>> response = pedidoController.filtrarHistorial(
                usuarioId, null, desde, hasta);
        assertEquals(1, response.getBody().size());
    }

    @Test
    void obtenerDetalleHistorial_DeberiaRetornarDetalleCompleto() {
        Long pedidoId = 1L;
        PedidoHistorialDTO expected = new PedidoHistorialDTO();
        expected.setPedidoId(pedidoId);
        when(pedidoService.obtenerDetallePedido(pedidoId)).thenReturn(expected);
        ResponseEntity<PedidoHistorialDTO> response = pedidoController.obtenerDetalleHistorial(pedidoId);

        assertEquals(200, response.getStatusCodeValue());
        assertEquals(pedidoId, response.getBody().getPedidoId());
    }
}
