package com.grupo8.petshop.repository;

import com.grupo8.petshop.dto.entidades.DetalleEnvioDTO;
import com.grupo8.petshop.dto.utils.ProductoMasVendidoDTO;
import com.grupo8.petshop.dto.utils.VentasProductoDTO;
import com.grupo8.petshop.entity.DetallePedido;
import com.grupo8.petshop.entity.Pedido;
import com.grupo8.petshop.entity.Variante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface IDetallePedidoRepository extends JpaRepository<DetallePedido, Long> {
    @Query("""
SELECT new com.grupo8.petshop.dto.utils.ProductoMasVendidoDTO(
    p.producto.productoId, 
    p.producto.nombre, 
    p.producto.categoria.nombre,
    SUM(p.cantidad)
)
FROM DetallePedido p
WHERE p.pedido.fechaRegistro BETWEEN :start AND :end
AND (p.pedido.estadoPago IS NULL OR p.pedido.estadoPago = com.grupo8.petshop.util.EstadoPago.PAGADO)
GROUP BY p.producto.productoId, p.producto.nombre, p.producto.categoria.nombre
ORDER BY SUM(p.cantidad) DESC
""")
    List<ProductoMasVendidoDTO> obtenerProductosMasVendidos(@Param("start") LocalDateTime start,
                                                            @Param("end") LocalDateTime end);

    @Query("""
SELECT new com.grupo8.petshop.dto.utils.VentasProductoDTO(
    p.producto.productoId,
    p.producto.nombre,
    p.producto.categoria.nombre,
    SUM(p.cantidad),
    SUM(p.subtotal)
)
FROM DetallePedido p
WHERE p.pedido.fechaRegistro BETWEEN :start AND :end
AND (p.pedido.estadoPago IS NULL OR p.pedido.estadoPago = com.grupo8.petshop.util.EstadoPago.PAGADO)
GROUP BY p.producto.productoId, p.producto.nombre, p.producto.categoria.nombre
ORDER BY SUM(p.subtotal) DESC
""")
    List<VentasProductoDTO> obtenerVentasPorProductoYCategoria(@Param("start") LocalDateTime start,
                                                               @Param("end") LocalDateTime end);
    List<DetallePedido> findByVarianteAndPedido_FechaRegistroAfter(Variante variante, LocalDateTime fecha);

    List<DetallePedido> findByPedido (Pedido pedido);

    @Query("""
            select new com.grupo8.petshop.dto.entidades.DetalleEnvioDTO(
                d.pedido.pedidoId, d.detalleId, v.varianteId, d.producto.nombre, t.valor, c.valor, w.valor, d.cantidad)
            from DetallePedido d join d.variante v
            left join v.talla t left join v.color c left join v.peso w
            where d.pedido.pedidoId in :pedidoIds
            order by d.pedido.pedidoId, d.detalleId
            """)
    List<DetalleEnvioDTO> consultarItemsDeEnvio(@Param("pedidoIds") List<Long> pedidoIds);
}
