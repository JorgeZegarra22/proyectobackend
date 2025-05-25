package com.grupo8.petshop.repository;

import com.grupo8.petshop.entity.Pedido;
import com.grupo8.petshop.util.EstadoPedido;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public interface PedidoRepositoryCustom {
    List<Pedido> findByUsuarioIdWithDetails(Long usuarioId);
    List<Pedido> findByUsuarioIdAndFilters(Long usuarioId, EstadoPedido estado,
                                           LocalDateTime fechaInicio, LocalDateTime fechaFin);
}