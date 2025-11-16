package com.grupo8.petshop;

import com.grupo8.petshop.dto.utils.VarianteConDemandaDTO;
import com.grupo8.petshop.entity.Producto;
import com.grupo8.petshop.entity.Variante;
import com.grupo8.petshop.repository.IProductoRepository;
import com.grupo8.petshop.repository.IVarianteRepository;
import com.grupo8.petshop.service.IVarianteService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class VarianteServiceLoadTest {

    @Autowired
    private IVarianteService varianteService;

    @Autowired
    private IVarianteRepository varianteRepository;

    @Autowired
    private IProductoRepository productoRepository;

    private static final int TEST_DATA_SIZE = 100;
    private static final long MAX_ACCEPTABLE_TIME_MS = 2000;
    private Producto testProduct;

    @BeforeEach
    void setUp() {
        // Limpiar datos existentes primero
        varianteRepository.deleteAll();
        productoRepository.deleteAll();

        // Crear un único producto de prueba
        testProduct = productoRepository.save(
                Producto.builder()
                        .nombre("Producto Test")
                        .descripcion("Descripción de prueba")
                        .build()
        );

        // Insertar exactamente TEST_DATA_SIZE variantes
        List<Variante> variantes = IntStream.range(0, TEST_DATA_SIZE)
                .mapToObj(i -> {
                    Variante variante = new Variante();
                    variante.setProducto(testProduct);
                    variante.setPrecioOriginal(100 + i);
                    variante.setPrecioOferta(90 + i);
                    variante.setStockMinimo(10);
                    return variante;
                })
                .toList();

        varianteRepository.saveAll(variantes);
    }

    @AfterEach
    void tearDown() {
        // Limpiar después de cada test (opcional, @Transactional ya maneja esto)
        varianteRepository.deleteAll();
        productoRepository.deleteAll();
    }

    @Test
    void testRendimiento_ConsultaConDatosMasivos() {
        // Verificar datos iniciales
        long countBefore = varianteRepository.count();
        assertEquals(TEST_DATA_SIZE, countBefore,
                "Debe haber exactamente " + TEST_DATA_SIZE + " variantes de prueba");

        // Ejecución de prueba
        long startTime = System.nanoTime();
        List<VarianteConDemandaDTO> resultado = varianteService.obtenerVariantesConBajoStockYDemanda();
        long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);

        // Resultados y diagnóstico
        System.out.println("\n=== Resultados de Prueba ===");
        System.out.println("Variantes en DB: " + countBefore);
        System.out.println("Tiempo ejecución: " + durationMs + " ms");
        System.out.println("Registros obtenidos: " + resultado.size());

        // Verificar contenido de los resultados
        resultado.forEach(r -> {
            assertNotNull(r.getVarianteId());
            assertTrue(r.getStockUtil() < r.getStockMinimo(),
                    "El registro con ID " + r.getVarianteId() + " no tiene stock bajo");
        });

        // Aserciones mejoradas
        assertAll(
                () -> assertEquals(TEST_DATA_SIZE, resultado.size(),
                        "Número incorrecto de resultados. ¿Hay datos preexistentes?"),
                () -> assertTrue(durationMs < MAX_ACCEPTABLE_TIME_MS,
                        "La consulta tardó demasiado: " + durationMs + " ms")
        );
    }
}