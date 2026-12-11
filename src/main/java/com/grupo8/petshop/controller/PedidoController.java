package com.grupo8.petshop.controller;

import com.grupo8.petshop.dto.entidades.PedidoDTO;
import com.grupo8.petshop.dto.entidades.PedidoHistorialDTO;
import com.grupo8.petshop.entity.Pedido;
import com.grupo8.petshop.entity.Variante;
import com.grupo8.petshop.service.IPedidoService;
import com.grupo8.petshop.service.imp.PdfService;
import org.springframework.http.HttpHeaders;
import com.grupo8.petshop.util.EstadoPedido;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/pedido")
public class PedidoController {
    private final IPedidoService pedidoService;

    public PedidoController(IPedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }


    @GetMapping
    public ResponseEntity<List<Pedido>> traerTodos() {
        return ResponseEntity.ok(pedidoService.searchAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Pedido> buscarPedidoPorId(@PathVariable Long id) {
        Optional<Pedido> pedido = pedidoService.searchForId(id);
        if (pedido.isPresent()) {
            return ResponseEntity.ok(pedido.get());
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<String> actualizarPedido(@PathVariable Long id, @RequestBody PedidoDTO pedidoDTO) {
        pedidoService.updatePedido(id, pedidoDTO);
        return ResponseEntity.ok("{\"message\": \"Pedido actualizado\"}");
    }


    @GetMapping("/mis-pedidos")
    public ResponseEntity<List<Pedido>> obtenerPedidosDelUsuario() {
            List<Pedido> pedidos = pedidoService.obtenerPedidosDelUsuarioAutenticado();
            return ResponseEntity.ok(pedidos);

    }

    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<List<Pedido>> getPedidosByUsuario(@PathVariable Long usuarioId) {
        List<Pedido> pedidos = pedidoService.searchByUsuario(usuarioId);
        return ResponseEntity.ok(pedidos);
    }

    @GetMapping("/comprobante/{pedidoId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR') or @accesoPropietario.pedido(authentication, #p0)")
    public ResponseEntity<byte[]> descargarComprobante(@PathVariable Long pedidoId) {
        return pedidoService.generarComprobantePDFResponse(pedidoId);
    }

    @GetMapping("/historial/{usuarioId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR') or @accesoPropietario.usuario(authentication, #p0)")
    public ResponseEntity<List<PedidoHistorialDTO>> obtenerHistorialCompleto(
            @PathVariable Long usuarioId) {
        return ResponseEntity.ok(pedidoService.obtenerHistorialCompleto(usuarioId));
    }

    @GetMapping("/historial/filtrado/{usuarioId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR') or @accesoPropietario.usuario(authentication, #p0)")
    public ResponseEntity<List<PedidoHistorialDTO>> filtrarHistorial(
            @PathVariable Long usuarioId,
            @RequestParam(required = false) EstadoPedido estado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta) {

        return ResponseEntity.ok(
                pedidoService.filtrarPedidos(usuarioId, estado, desde, hasta)
        );
    }

    @GetMapping("/historial/detalle/{pedidoId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR') or @accesoPropietario.pedido(authentication, #p0)")
    public ResponseEntity<PedidoHistorialDTO> obtenerDetalleHistorial(
            @PathVariable Long pedidoId) {
        return ResponseEntity.ok(pedidoService.obtenerDetallePedido(pedidoId));
    }
}
