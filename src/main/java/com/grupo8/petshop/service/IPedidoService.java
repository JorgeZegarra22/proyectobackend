package com.grupo8.petshop.service;

import com.grupo8.petshop.dto.entidades.PedidoDTO;
import com.grupo8.petshop.dto.entidades.PedidoHistorialDTO;
import com.grupo8.petshop.entity.Mascota;
import com.grupo8.petshop.entity.Pedido;
import com.grupo8.petshop.entity.Variante;
import org.springframework.http.ResponseEntity;
import com.grupo8.petshop.util.EstadoPedido;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IPedidoService {
    Optional<Pedido> searchForId(Long id);

    List<Pedido> searchAll();

    void updatePedido(Long id, PedidoDTO pedidoDTO);

    List<Pedido> searchByUsuario(Long usuarioId);

    List<Pedido> obtenerPedidosDelUsuarioAutenticado();

    ResponseEntity<byte[]> generarComprobantePDFResponse(Long pedidoId);

    List<PedidoHistorialDTO> obtenerHistorialCompleto(Long usuarioId);

    List<PedidoHistorialDTO> filtrarPedidos(Long usuarioId, EstadoPedido estado,
                                            LocalDateTime fechaInicio, LocalDateTime fechaFin);
    PedidoHistorialDTO obtenerDetallePedido(Long pedidoId);
}
