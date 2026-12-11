package com.grupo8.petshop.controller;

import com.grupo8.petshop.dto.entidades.CambioEstadoPedido;
import com.grupo8.petshop.dto.entidades.UbicacionEntrega;
import com.grupo8.petshop.service.imp.PedidoService;
import com.grupo8.petshop.service.imp.UbicacionEntregaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/pedido/{id}")
@RequiredArgsConstructor
public class SeguimientoPedidoController {
    private final PedidoService pedidos;
    private final UbicacionEntregaService ubicaciones;

    @PutMapping("/estado")
    @PreAuthorize("hasAnyRole('ADMIN','VENDEDOR')")
    public ResponseEntity<Void> cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstadoPedido cambio,
                                               Authentication usuario) {
        pedidos.cambiarEstado(id, cambio, usuario.getName());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/ubicacion")
    @PreAuthorize("hasAnyRole('ADMIN','VENDEDOR')")
    public UbicacionEntrega actualizarUbicacion(@PathVariable Long id, @Valid @RequestBody UbicacionEntrega.Cambio cambio,
                                                Authentication usuario) {
        return ubicaciones.actualizar(id, cambio, usuario);
    }

    @GetMapping("/ubicacion")
    @PreAuthorize("hasAnyRole('ADMIN','VENDEDOR') or @accesoPropietario.pedido(authentication, #p0)")
    public ResponseEntity<UbicacionEntrega> consultarUbicacion(@PathVariable Long id) {
        var ubicacion = ubicaciones.consultar(id);
        return ubicacion == null
                ? ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build()
                : ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(ubicacion);
    }
}
