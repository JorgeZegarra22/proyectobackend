package com.grupo8.petshop.config;

import com.grupo8.petshop.entity.Usuario;
import com.grupo8.petshop.repository.IUsuarioRepository;
import com.grupo8.petshop.util.Rol;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;

@Component
@ConditionalOnProperty(name = "petshop.bootstrap.admin.password")
public class AdminInitializer implements CommandLineRunner {
    private static final Logger LOGGER = LoggerFactory.getLogger(AdminInitializer.class);
    private static final String CORREO = "admin@petshop.com";

    private final IUsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final String contrasena;
    private final boolean crearCuentasDemo;

    public AdminInitializer(IUsuarioRepository usuarios, PasswordEncoder passwordEncoder,
                            @Value("${petshop.bootstrap.admin.password}") String contrasena,
                            @Value("${petshop.bootstrap.demo-accounts:false}") boolean crearCuentasDemo) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.contrasena = contrasena;
        this.crearCuentasDemo = crearCuentasDemo;
    }

    @Override
    public void run(String... args) {
        boolean faltaAdmin = !usuarios.existsByRol(Rol.ADMIN);
        if (!faltaAdmin && !crearCuentasDemo) {
            return;
        }
        if (contrasena.isBlank() || contrasena.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Configura una contraseña válida para el administrador inicial.");
        }

        if (faltaAdmin) crearCuenta("Administrador PetShop", CORREO, Rol.ADMIN);
        if (crearCuentasDemo) {
            crearCuenta("Cliente PetShop", "cliente@petshop.com", Rol.CLIENTE);
            crearCuenta("Vendedor PetShop", "vendedor@petshop.com", Rol.VENDEDOR);
        }
    }

    private void crearCuenta(String nombre, String correo, Rol rol) {
        if (cuentaExiste(correo, rol)) return;

        var cuenta = Usuario.builder()
                .nombre(nombre)
                .correo(correo)
                .contrasena(passwordEncoder.encode(contrasena))
                .rol(rol)
                .verificado(true)
                .isDeleted(false)
                .puntos(0)
                .favoritos(new HashSet<>())
                .build();

        try {
            usuarios.saveAndFlush(cuenta);
        } catch (DataIntegrityViolationException error) {
            if ((rol == Rol.ADMIN && usuarios.existsByRol(Rol.ADMIN)) || cuentaExiste(correo, rol)) {
                return;
            }
            throw error;
        }
        LOGGER.info("Cuenta inicial creada y verificada: {} ({})", correo, rol);
    }

    private boolean cuentaExiste(String correo, Rol rol) {
        return usuarios.findByCorreo(correo).map(usuario -> {
            if (usuario.getRol() != rol) {
                throw new IllegalStateException("El correo de la cuenta inicial pertenece a otro rol: " + correo);
            }
            return true;
        }).orElse(false);
    }
}
