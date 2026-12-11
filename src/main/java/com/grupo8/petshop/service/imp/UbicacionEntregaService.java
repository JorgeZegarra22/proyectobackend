package com.grupo8.petshop.service.imp;

import com.grupo8.petshop.dto.entidades.UbicacionEntrega;
import com.grupo8.petshop.entity.Pedido;
import com.grupo8.petshop.repository.IPedidoRepository;
import com.grupo8.petshop.util.EstadoPedido;
import com.grupo8.petshop.util.ModoEntrega;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class UbicacionEntregaService {
    private final IPedidoRepository pedidos;
    private final ApplicationEventPublisher eventos;

    @Value("${petshop.seguimiento.simulacion:false}")
    private boolean simulacion;

    public record Actualizada(Long pedidoId, UbicacionEntrega ubicacion) {
        public String destino() {
            return "/topic/pedido/" + pedidoId + "/ubicacion";
        }
    }

    @Transactional
    public UbicacionEntrega actualizar(Long id, UbicacionEntrega.Cambio cambio, Authentication usuario) {
        var pedido = pedidos.bloquearPorId(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido no encontrado."));
        if (!rastreoActivo(pedido)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El pedido debe estar en camino y tener un repartidor.");
        }
        boolean admin = usuario.getAuthorities().stream().anyMatch(rol -> rol.getAuthority().equals("ROLE_ADMIN"));
        if (!admin && !pedidos.esRepartidor(id, usuario.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el repartidor asignado puede compartir su ubicación.");
        }
        if (cambio.simulada() && !simulacion) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La simulación está deshabilitada.");
        }
        if (!Double.isFinite(cambio.latitud()) || !Double.isFinite(cambio.longitud())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Las coordenadas deben ser finitas.");
        }
        pedido.setLatitudEntrega(cambio.latitud());
        pedido.setLongitudEntrega(cambio.longitud());
        pedido.setUbicacionActualizada(Instant.now());
        pedido.setUbicacionSimulada(cambio.simulada());
        var ubicacion = posicion(pedido);
        eventos.publishEvent(new Actualizada(id, ubicacion));
        return ubicacion;
    }

    @Transactional(readOnly = true)
    public UbicacionEntrega consultar(Long id) {
        var pedido = pedidos.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido no encontrado."));
        return rastreoActivo(pedido) && pedido.getUbicacionActualizada() != null ? posicion(pedido) : null;
    }

    void finalizar(Pedido pedido) {
        pedido.setLatitudEntrega(null);
        pedido.setLongitudEntrega(null);
        pedido.setUbicacionActualizada(null);
        pedido.setUbicacionSimulada(false);
        eventos.publishEvent(new Actualizada(pedido.getPedidoId(),
                new UbicacionEntrega(null, null, Instant.now(), false, true)));
    }

    private boolean rastreoActivo(Pedido pedido) {
        return pedido.getModoEntrega() == ModoEntrega.ENVIO && pedido.getRepartidorId() != null
                && pedido.getEstadoPedido() == EstadoPedido.EN_CAMINO;
    }

    private UbicacionEntrega posicion(Pedido pedido) {
        return new UbicacionEntrega(pedido.getLatitudEntrega(), pedido.getLongitudEntrega(),
                pedido.getUbicacionActualizada(), pedido.isUbicacionSimulada(), false);
    }
}
