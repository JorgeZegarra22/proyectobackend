package com.grupo8.petshop.repository;

import com.grupo8.petshop.entity.CalificacionServicio;
import com.grupo8.petshop.entity.Servicio;
import com.grupo8.petshop.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ICalificacionServicioRepository extends JpaRepository<CalificacionServicio, Long> {
    Optional<CalificacionServicio> findByUsuarioAndServicio(Usuario usuario, Servicio servicio);
    List<CalificacionServicio> findByServicioOrderByFechaRegistroDesc(Servicio servicio);

    @Query("SELECT AVG(c.calificacion) FROM CalificacionServicio c WHERE c.servicio.servicioId = :servicioId")
    Double obtenerPromedioPorServicio(@Param("servicioId") Long servicioId);
}
