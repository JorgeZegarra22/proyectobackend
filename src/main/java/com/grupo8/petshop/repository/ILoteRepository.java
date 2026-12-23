package com.grupo8.petshop.repository;

import com.grupo8.petshop.dto.entidades.LoteInventarioDTO;
import com.grupo8.petshop.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ILoteRepository extends JpaRepository<Lote, Long> {
    @Modifying
    @Query("update Lote l set l.stock = l.stock + :cantidad where l.loteId = :id")
    int devolverReserva(@Param("id") Long id, @Param("cantidad") int cantidad);

    List<Lote> findByCompra(Compra compra);
    List<Lote> findByVariante(Variante variante);
    List<Lote> findByVarianteAndIsDeletedFalse(Variante variante);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select l from Lote l
            where l.variante.varianteId = :varianteId and l.isDeleted = false and l.stock > 0
              and (l.fechaVencimiento is null or l.fechaVencimiento > :hoy)
            order by l.loteId
            """)
    List<Lote> bloquearDisponibles(@Param("varianteId") Long varianteId, @Param("hoy") LocalDate hoy);

    String FILTRO_INVENTARIO = """
            from Lote l join l.variante v join v.producto p
            where l.isDeleted = false and v.isDeleted = false and p.isDeleted = false
              and (:texto = '' or l.loteId = :loteId or locate(lower(:texto), lower(p.nombre)) > 0)
            """;

    @Query(value = """
            select new com.grupo8.petshop.dto.entidades.LoteInventarioDTO(
                l.loteId, v.varianteId, p.nombre, l.stock, l.fechaVencimiento)
            """ + FILTRO_INVENTARIO + "order by p.nombre, l.loteId",
            countQuery = "select count(l) " + FILTRO_INVENTARIO)
    Page<LoteInventarioDTO> consultarInventario(@Param("texto") String texto,
            @Param("loteId") Long loteId, Pageable pageable);

    @Transactional
    @Modifying
    @Query("""
            update Lote l set l.stock = :nuevo
            where l.loteId = :id and l.isDeleted = false and l.stock = :anterior
            """)
    int actualizarStock(@Param("id") Long id, @Param("anterior") int anterior, @Param("nuevo") int nuevo);

    @Query("""
    SELECT SUM(l.stock)
    FROM Lote l
    WHERE l.variante.producto = :producto
    AND l.isDeleted = false
    AND l.variante.isDeleted = false
""")
    Integer obtenerStockTotalPorProducto(@Param("producto") Producto producto);
}
