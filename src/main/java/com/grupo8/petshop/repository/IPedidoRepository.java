package com.grupo8.petshop.repository;

import com.grupo8.petshop.dto.entidades.PedidoEnvioDTO;
import com.grupo8.petshop.entity.Pedido;
import com.grupo8.petshop.entity.Producto;
import com.grupo8.petshop.entity.Usuario;
import com.grupo8.petshop.util.EstadoPedido;
import com.grupo8.petshop.util.ModoEntrega;
import com.grupo8.petshop.util.ProgresoEntrega;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
public interface IPedidoRepository extends JpaRepository<Pedido, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.pedidoId = :id")
    Optional<Pedido> bloquearPorId(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.stripeSessionId = :sesion")
    Optional<Pedido> bloquearSesion(@Param("sesion") String sesion);

    Optional<Pedido> findByStripeSessionIdAndUsuarioCorreo(String sessionId, String correo);

    boolean existsByPedidoIdAndUsuarioCorreoAndEstadoPedidoAndRepartidorIdIsNotNull(
            Long id, String correo, EstadoPedido estado);

    @Query("""
            select count(p) > 0 from Pedido p, Usuario u
            where p.pedidoId = :id and p.repartidorId = u.usuarioId and u.correo = :correo
            """)
    boolean esRepartidor(@Param("id") Long id, @Param("correo") String correo);

    String FILTRO_ENVIOS = """
            from Pedido p join p.usuario u
            where (p.estadoPago is null or p.estadoPago = com.grupo8.petshop.util.EstadoPago.PAGADO)
              and (:modo is null or p.modoEntrega = :modo) and p.estadoPedido in :estados
              and (p.progresoEntrega is null or p.progresoEntrega = :progreso)
            """;

    @Query(value = """
            select new com.grupo8.petshop.dto.entidades.PedidoEnvioDTO(
                p.pedidoId, u.nombre, u.correo, p.fechaRegistro, p.montoTotal, p.estadoPedido, p.direccionEnvio, p.numeroSeguimiento, p.repartidorId,
                p.modoEntrega, p.metodoPago, p.estadoPago, p.tiempoEstimadoEntrega)
            """ + FILTRO_ENVIOS + "order by p.fechaRegistro, p.pedidoId",
            countQuery = "select count(p) " + FILTRO_ENVIOS)
    Page<PedidoEnvioDTO> consultarPendientesDeEnvio(@Param("modo") ModoEntrega modo,
            @Param("estados") List<EstadoPedido> estados, @Param("progreso") ProgresoEntrega progreso,
            Pageable pageable);

    String FILTRO_GESTION = """
            from Pedido p join p.usuario u
            where (:estado is null or p.estadoPedido = :estado)
              and (:q = '' or p.pedidoId = :numero or locate(lower(:q), lower(u.nombre)) > 0
                   or locate(lower(:q), lower(u.correo)) > 0)
            """;

    @Query(value = """
            select new com.grupo8.petshop.dto.entidades.PedidoEnvioDTO(
                p.pedidoId, u.nombre, u.correo, p.fechaRegistro, p.montoTotal, p.estadoPedido, p.direccionEnvio, p.numeroSeguimiento, p.repartidorId,
                p.modoEntrega, p.metodoPago, p.estadoPago, p.tiempoEstimadoEntrega)
            """ + FILTRO_GESTION + "order by p.fechaRegistro desc, p.pedidoId desc",
            countQuery = "select count(p) " + FILTRO_GESTION)
    Page<PedidoEnvioDTO> consultarGestion(@Param("estado") EstadoPedido estado,
            @Param("q") String q, @Param("numero") Long numero, Pageable pageable);

    List<Pedido> findByUsuario(Usuario usuario);

    Optional<Pedido> findByUsuarioAndClaveConfirmacion(Usuario usuario, String claveConfirmacion);
    @Query("SELECT p.estadoPedido, COUNT(p) FROM Pedido p GROUP BY p.estadoPedido")
    List<Object[]> countPedidosByEstado();

    @Query("SELECT SUM(p.montoTotal) FROM Pedido p WHERE p.estadoPedido = :estado")
    Float sumMontoTotalByEstado(@Param("estado") EstadoPedido estado);

    @Query("SELECT COUNT(p) FROM Pedido p WHERE p.fechaRegistro BETWEEN :start AND :end")
    Long countByFechaRegistroBetween(LocalDateTime start, LocalDateTime end);

    // DetallePedidoRepository
    @Query("SELECT dp.producto.nombre, SUM(dp.cantidad) as total FROM DetallePedido dp WHERE (dp.pedido.estadoPago IS NULL OR dp.pedido.estadoPago = com.grupo8.petshop.util.EstadoPago.PAGADO) GROUP BY dp.producto ORDER BY total DESC")
    List<Object[]> findTopProductosVendidos();

    // HistorialInteraccionRepository
    @Query("""
   SELECT hi.producto.nombre,
          SUM(CASE WHEN hi.tipoInteraccion = 'VISTA' THEN 1 ELSE 0 END),
          SUM(CASE WHEN hi.tipoInteraccion = 'CARRITO' THEN 1 ELSE 0 END),
          SUM(CASE WHEN hi.tipoInteraccion = 'COMPRA' THEN 1 ELSE 0 END)
   FROM HistorialInteraccion hi
   GROUP BY hi.producto.nombre
""")
    List<Object[]> getConversionesPorProducto();
    @Query("SELECT p.estadoPedido, COUNT(p) FROM Pedido p WHERE p.fechaRegistro BETWEEN :start AND :end GROUP BY p.estadoPedido")
    List<Object[]> countPedidosByEstadoBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);


    @Query("SELECT SUM(p.montoTotal) FROM Pedido p WHERE (p.estadoPago IS NULL OR p.estadoPago = com.grupo8.petshop.util.EstadoPago.PAGADO) AND p.estadoPedido IN :estados AND p.fechaRegistro BETWEEN :start AND :end")
    Float sumMontoTotalByEstadoBetween(@Param("estados") List<EstadoPedido> estados,
                                       @Param("start") LocalDateTime start,
                                       @Param("end") LocalDateTime end);

    // Calificación de producto
    @Query("""
    SELECT COUNT(d) > 0
    FROM DetallePedido d
    JOIN d.pedido p
    WHERE p.usuario = :usuario
      AND p.estadoPedido in :estados
      AND d.producto = :producto
""")
    boolean existsByUsuarioAndEstadoAndContieneProducto(
            @Param("usuario") Usuario usuario,
            @Param("estados") List<EstadoPedido> estados,
            @Param("producto") Producto producto
    );
}
