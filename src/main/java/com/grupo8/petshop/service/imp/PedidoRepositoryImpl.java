package com.grupo8.petshop.service.imp;

import com.grupo8.petshop.entity.DetallePedido;
import com.grupo8.petshop.entity.Pedido;
import com.grupo8.petshop.repository.PedidoRepositoryCustom;
import com.grupo8.petshop.util.EstadoPedido;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class PedidoRepositoryImpl implements PedidoRepositoryCustom {

    private final EntityManager em;

    // En repositorio custom:

    @Override
    public List<Pedido> findByUsuarioId(Long usuarioId) {
        return em.createQuery("""
        SELECT p FROM Pedido p
        WHERE p.usuario.usuarioId = :usuarioId
        ORDER BY p.fechaRegistro DESC
        """, Pedido.class)
                .setParameter("usuarioId", usuarioId)
                .getResultList();
    }

    @Override
    public List<Pedido> findByUsuarioIdAndFilters(Long usuarioId, EstadoPedido estado,
                                                  LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Pedido> cq = cb.createQuery(Pedido.class);
        Root<Pedido> pedido = cq.from(Pedido.class);

        List<Predicate> predicates = new ArrayList<>();
        predicates.add(cb.equal(pedido.get("usuario").get("usuarioId"), usuarioId));

        if (estado != null) {
            predicates.add(cb.equal(pedido.get("estadoPedido"), estado));
        }

        if (fechaInicio != null) predicates.add(cb.greaterThanOrEqualTo(pedido.get("fechaRegistro"), fechaInicio));
        if (fechaFin != null) predicates.add(cb.lessThanOrEqualTo(pedido.get("fechaRegistro"), fechaFin));

        cq.where(predicates.toArray(new Predicate[0]))
                .orderBy(cb.desc(pedido.get("fechaRegistro")));

        return em.createQuery(cq).getResultList();
    }

    // Nuevo método para buscar detalles por pedidoId con fetch producto:
    public List<DetallePedido> findDetallesByPedidoId(Long pedidoId) {
        return em.createQuery("""
        SELECT d FROM DetallePedido d
        JOIN FETCH d.producto
        WHERE d.pedido.pedidoId = :pedidoId
        """, DetallePedido.class)
                .setParameter("pedidoId", pedidoId)
                .getResultList();
    }

}