package com.grupo8.petshop.repository;

import com.grupo8.petshop.entity.CalificacionProducto;
import com.grupo8.petshop.entity.Producto;
import com.grupo8.petshop.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CalificacionProductoRepository extends JpaRepository<CalificacionProducto, Long> {

    // Verifica si existe una calificación para un usuario y producto específicos
    boolean existsByUsuarioAndProducto(Usuario usuario, Producto producto);

    // Obtiene la calificación específica de un usuario para un producto
    Optional<CalificacionProducto> findByUsuarioAndProducto(Usuario usuario, Producto producto);

    // Lista todas las calificaciones de un producto ordenadas por fecha descendente
    List<CalificacionProducto> findByProductoOrderByFechaDesc(Producto producto);

    // Calcula el promedio de calificaciones para un producto
    @Query("SELECT AVG(c.calificacion) FROM CalificacionProducto c WHERE c.producto = :producto")
    Double calcularPromedioCalificaciones(@Param("producto") Producto producto);

}
