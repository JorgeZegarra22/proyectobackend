package com.grupo8.petshop.service.imp;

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

    @Override
    public List<Pedido> findByUsuarioIdWithDetails(Long usuarioId) {
        return em.createQuery("""
            SELECT DISTINCT p FROM Pedido p
            LEFT JOIN FETCH p.detalles d
            LEFT JOIN FETCH d.producto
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
        pedido.fetch("detalles", JoinType.LEFT).fetch("producto", JoinType.LEFT);

        List<Predicate> predicates = new ArrayList<>();
        predicates.add(cb.equal(pedido.get("usuario").get("usuarioId"), usuarioId));

        if (estado != null) {
            predicates.add(cb.equal(pedido.get("estadoPedido"), estado));
        }

        if (fechaInicio != null && fechaFin != null) {
            predicates.add(cb.between(pedido.get("fechaRegistro"), fechaInicio, fechaFin));
        }

        cq.where(predicates.toArray(new Predicate[0]))
                .orderBy(cb.desc(pedido.get("fechaRegistro")));

        return em.createQuery(cq).getResultList();
    }
}