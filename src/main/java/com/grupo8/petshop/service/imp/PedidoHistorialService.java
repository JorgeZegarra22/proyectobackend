package com.grupo8.petshop.service.imp;

import com.grupo8.petshop.dto.entidades.PedidoHistorialDTO;
import com.grupo8.petshop.entity.Pedido;
import com.grupo8.petshop.repository.PedidoRepositoryCustom;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PedidoHistorialService {

    private final PedidoRepositoryCustom pedidoRepositoryCustom;

    public List<PedidoHistorialDTO> obtenerHistorialCompleto(Long usuarioId) {
        List<Pedido> pedidos = pedidoRepositoryCustom.findByUsuarioIdWithDetails(usuarioId);
        return convertirADTO(pedidos);
    }

    private List<PedidoHistorialDTO> convertirADTO(List<Pedido> pedidos) {
        return pedidos.stream().map(this::mapearADTO).collect(Collectors.toList());
    }

    private PedidoHistorialDTO mapearADTO(Pedido pedido) {
        PedidoHistorialDTO dto = new PedidoHistorialDTO();

        return dto;
    }
}