package com.grupo8.petshop.service.imp;

import com.grupo8.petshop.dto.entidades.DetalleEnvioDTO;
import com.grupo8.petshop.dto.entidades.PedidoEnvioDTO;
import com.grupo8.petshop.repository.IDetallePedidoRepository;
import com.grupo8.petshop.repository.IPedidoRepository;
import com.grupo8.petshop.util.EstadoPedido;
import com.grupo8.petshop.util.ModoEntrega;
import com.grupo8.petshop.util.ProgresoEntrega;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EnviosService {
    private final IPedidoRepository pedidos;
    private final IDetallePedidoRepository detalles;

    @Transactional(readOnly = true)
    public Page<PedidoEnvioDTO> consultar(Pageable pageable, boolean enCamino, ModoEntrega modo) {
        var estados = enCamino ? List.of(EstadoPedido.EN_CAMINO)
                : List.of(EstadoPedido.PAGADO, EstadoPedido.EN_PREPARACION);
        var progreso = enCamino ? ProgresoEntrega.EN_CAMINO : ProgresoEntrega.EN_ESPERA;
        return conItems(pedidos.consultarPendientesDeEnvio(enCamino ? ModoEntrega.ENVIO : modo, estados, progreso, pageable));
    }

    @Transactional(readOnly = true)
    public Page<PedidoEnvioDTO> gestion(Pageable pageable, String texto, EstadoPedido estado) {
        String q = texto.strip();
        String id = q.replaceFirst("^#", "");
        Long numero = id.matches("[0-9]{1,18}") ? Long.valueOf(id) : null;
        return conItems(pedidos.consultarGestion(estado, q, numero, pageable));
    }

    private Page<PedidoEnvioDTO> conItems(Page<PedidoEnvioDTO> pagina) {
        if (pagina.isEmpty()) {
            return pagina;
        }

        var pedidoIds = pagina.getContent().stream().map(PedidoEnvioDTO::pedidoId).toList();
        var itemsPorPedido = detalles.consultarItemsDeEnvio(pedidoIds).stream()
                .collect(Collectors.groupingBy(DetalleEnvioDTO::pedidoId));

        return pagina.map(pedido -> pedido.conItems(itemsPorPedido.getOrDefault(pedido.pedidoId(), List.of())));
    }
}
