package com.grupo8.petshop.config;

import com.grupo8.petshop.entity.Categoria;
import com.grupo8.petshop.entity.Servicio;
import com.grupo8.petshop.repository.ICategoriaRepository;
import com.grupo8.petshop.repository.IServicioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Profile("dev")
public class DevPatasPeruInitializer implements CommandLineRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(DevPatasPeruInitializer.class);

    private record SeedCategory(String nombre, String imagenUrl) {}
    private record SeedService(String nombre, String descripcion, String imagenAntes, String imagenDespues, String horario) {}

    private final ICategoriaRepository categorias;
    private final IServicioRepository servicios;

    public DevPatasPeruInitializer(
            ICategoriaRepository categorias,
            IServicioRepository servicios
    ) {
        this.categorias = categorias;
        this.servicios = servicios;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedCategories();
        seedServices();
    }

    private void seedCategories() {
        Set<String> existentes = categorias.findAll().stream()
                .map(c -> c.getNombre().trim().toLowerCase())
                .collect(Collectors.toSet());

        List<SeedCategory> requeridas = List.of(
                new SeedCategory("Alimentos", "https://dansmagamelle.fr/cdn/shop/articles/croquettes-sans-cereales-chien-chat_1200x1200_crop_center.png?v=1719911931&width=600"),
                new SeedCategory("Juguetes", "https://dam.elcorteingles.es/producto/www-001049512002343-00.jpg"),
                new SeedCategory("Ofertas", "https://images.unsplash.com/photo-1583511655857-d19b40a7a54e?auto=format&fit=crop&w=720&q=80"),
                new SeedCategory("Servicios", "https://images.unsplash.com/photo-1516734212186-a967f81ad0d7?auto=format&fit=crop&w=720&q=80")
        );

        for (SeedCategory cat : requeridas) {
            if (!existentes.contains(cat.nombre().toLowerCase())) {
                categorias.saveAndFlush(Categoria.builder()
                        .nombre(cat.nombre())
                        .imagenUrl(cat.imagenUrl())
                        .build());
                existentes.add(cat.nombre().toLowerCase());
            }
        }
        LOGGER.info("[DEV-SEED-CATS] Total categorías: {}", categorias.count());
    }

    private void seedServices() {
        Set<String> existentes = servicios.findAll().stream()
                .map(s -> s.getNombre().trim().toLowerCase())
                .collect(Collectors.toSet());

        List<SeedService> requeridos = List.of(
                new SeedService(
                        "Baño y corte completo",
                        "Baño medicado o hidratante, secado, corte higiénico, limpieza de oídos y corte de uñas. Duración aproximada: 90 min (S/ 55.00).",
                        "https://images.unsplash.com/photo-1516734212186-a967f81ad0d7?auto=format&fit=crop&w=720&q=80",
                        "https://images.unsplash.com/photo-1583511655857-d19b40a7a54e?auto=format&fit=crop&w=720&q=80",
                        "Lunes a Sábado, 09:00 - 18:00"
                ),
                new SeedService(
                        "Baño express y cepillado",
                        "Baño refrescante con shampoo hipoalergénico, cepillado profundo y perfume suave para perros y gatos. Duración: 45 min (S/ 35.00).",
                        "https://images.unsplash.com/photo-1548199973-03cce0bbc87b?auto=format&fit=crop&w=720&q=80",
                        "https://images.unsplash.com/photo-1537151608828-ea2b11777ee8?auto=format&fit=crop&w=720&q=80",
                        "Lunes a Domingo, 10:00 - 19:00"
                ),
                new SeedService(
                        "Consulta preventiva y desparasitación",
                        "Evaluación física general, control de peso y esquema de desparasitación interna y externa. Duración: 30 min (S/ 45.00).",
                        "https://images.unsplash.com/photo-1628009368231-7bb7cfcb0def?auto=format&fit=crop&w=720&q=80",
                        "https://images.unsplash.com/photo-1576201836106-db1758fd1c97?auto=format&fit=crop&w=720&q=80",
                        "Martes a Sábado, 09:30 - 17:30"
                )
        );

        for (SeedService srv : requeridos) {
            if (!existentes.contains(srv.nombre().toLowerCase())) {
                servicios.saveAndFlush(Servicio.builder()
                        .nombre(srv.nombre())
                        .descripcion(srv.descripcion())
                        .imagenAntes(srv.imagenAntes())
                        .imagenDespues(srv.imagenDespues())
                        .horario(srv.horario())
                        .build());
                existentes.add(srv.nombre().toLowerCase());
            }
        }
        LOGGER.info("[DEV-SEED-SERVICES] Total servicios: {}", servicios.count());
    }
}
