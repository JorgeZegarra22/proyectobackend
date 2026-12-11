package com.grupo8.petshop.repository;

import com.grupo8.petshop.entity.Usuario;
import com.grupo8.petshop.util.Rol;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface IUsuarioRepository extends JpaRepository<Usuario, Long> {
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("update Usuario u set u.puntos = u.puntos + :puntos where u.usuarioId = :id")
    int sumarPuntos(@org.springframework.data.repository.query.Param("id") Long id,
                    @org.springframework.data.repository.query.Param("puntos") int puntos);
    Optional<Usuario> findByCorreo(String correo);
    boolean existsByCorreo(String correo);
    boolean existsByRol(Rol rol);
    List<Usuario> findByRol(Rol rol);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.usuarioId = :id")
    Optional<Usuario> bloquearParaGestion(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.correo = :correo and u.isDeleted = false")
    Optional<Usuario> buscarActivoParaConfirmar(@Param("correo") String correo);
}
