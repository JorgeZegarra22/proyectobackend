package com.grupo8.petshop;

import com.grupo8.petshop.dto.utils.VarianteConDemandaDTO;
import com.grupo8.petshop.service.IVarianteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional // Añade esta anotación
class VarianteServiceEfficiencyTest {

    @Autowired
    private IVarianteService varianteService;

    @BeforeEach
    void warmUp() {
        varianteService.obtenerVariantesConBajoStockYDemanda();
    }
    @Test
    void testEficienciaCompleta_ObtenerVariantesConBajoStock() {
        // Ejecutar GC antes de medir para tener una línea base limpia
        System.gc();

        // Medición inicial más precisa
        long memoriaInicial = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
        long startTime = System.nanoTime();

        // Ejecutar múltiples veces para tener mediciones estables
        int ejecuciones = 5;
        List<VarianteConDemandaDTO> resultado = null;

        for(int i = 0; i < ejecuciones; i++) {
            resultado = varianteService.obtenerVariantesConBajoStockYDemanda();
        }

        long durationNs = (System.nanoTime() - startTime) / ejecuciones;
        long memoriaFinal = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();

        // Cálculos
        long durationMs = TimeUnit.NANOSECONDS.toMillis(durationNs);
        long memoriaUsadaBytes = (memoriaFinal - memoriaInicial) / ejecuciones;

        // Umbrales realistas para operaciones con base de datos
        long tiempoMaximoMs = 100; // Objetivo más ambicioso
        long memoriaMaximaKB = 512; // 0.5MB

        System.out.println("Métricas mejoradas:");
        System.out.println("Tiempo promedio ejecución: " + durationMs + " ms");
        System.out.println("Memoria promedio usada: " + (memoriaUsadaBytes/1024) + " KB");

        assertTrue(durationMs < tiempoMaximoMs,
                "Tiempo excedido. Considere optimizar consultas SQL o añadir índices");

        assertTrue(memoriaUsadaBytes < memoriaMaximaKB * 1024,
                "Memoria excedida. Revise cachés o carga de objetos innecesarios");

        assertNotNull(resultado);
    }
}