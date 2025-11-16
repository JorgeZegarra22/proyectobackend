package com.grupo8.petshop;

import com.grupo8.petshop.dto.utils.VarianteConStockDTO;
import com.grupo8.petshop.entity.Lote;
import com.grupo8.petshop.entity.Producto;
import com.grupo8.petshop.entity.Variante;
import com.grupo8.petshop.repository.ILoteRepository;
import com.grupo8.petshop.repository.IVarianteRepository;
import com.grupo8.petshop.service.imp.VarianteService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class VarianteStockServiceTest {

    @Mock
    private IVarianteRepository varianteRepository;

    @Mock
    private ILoteRepository loteRepository;

    @InjectMocks
    private VarianteService varianteService;

    @Test
    public void testAlertaStockCritico() {
        // 1. Setup test data
        Producto producto = new Producto();
        producto.setProductoId(1L);
        producto.setNombre("Comida Premium para Perros");

        Variante variante = Variante.builder()
                .varianteId(1L)
                .producto(producto)
                .stockMinimo(10)
                .isDeleted(false)
                .build();

        // Lotes with stock below critical threshold
        Lote loteUtil = new Lote(1L, null, variante, null, LocalDate.now().plusDays(30), 5, false);
        Lote loteVencido = new Lote(2L, null, variante, LocalDate.now().minusDays(1), LocalDate.now().minusDays(60), 3, false);

        // 2. Configure mocks
        when(varianteRepository.findAll()).thenReturn(List.of(variante));
        when(loteRepository.findByVarianteAndIsDeletedFalse(variante))
                .thenReturn(List.of(loteUtil, loteVencido));

        // 3. Execute the method
        List<VarianteConStockDTO> result = varianteService.obtenerVariantesConBajoStock();

        // 4. Verify the results
        assertEquals(1, result.size(), "Should return 1 variant with low stock");

        VarianteConStockDTO dto = result.get(0);
        assertEquals(1L, dto.getVarianteId());
        assertEquals("Comida Premium para Perros", dto.getNombreProducto());
        assertEquals(5, dto.getStockUtil());
        assertEquals(3, dto.getStockVencido());
        assertEquals(10, dto.getStockMinimo());
        assertFalse(dto.isSinLotes());

        // 5. Verify interactions
        verify(varianteRepository).findAll();
        verify(loteRepository).findByVarianteAndIsDeletedFalse(variante);
    }

    @Test
    public void testAlertaStockCritico_SinLotes() {
        // Setup
        Variante variante = Variante.builder()
                .varianteId(1L)
                .stockMinimo(10)
                .isDeleted(false)
                .build();

        when(varianteRepository.findAll()).thenReturn(List.of(variante));
        when(loteRepository.findByVarianteAndIsDeletedFalse(variante))
                .thenReturn(Collections.emptyList());

        // Execute
        List<VarianteConStockDTO> result = varianteService.obtenerVariantesConBajoStock();

        // Verify
        assertEquals(1, result.size());
        assertTrue(result.get(0).isSinLotes());
        assertEquals(0, result.get(0).getStockUtil());
        assertEquals(0, result.get(0).getStockVencido());
    }

    @Test
    public void testAlertaStockCritico_StockSuficiente() {
        // Setup
        Variante variante = Variante.builder()
                .varianteId(1L)
                .stockMinimo(10)
                .isDeleted(false)
                .build();

        Lote lote = new Lote(1L, null, variante, null, LocalDate.now(), 15, false);

        when(varianteRepository.findAll()).thenReturn(List.of(variante));
        when(loteRepository.findByVarianteAndIsDeletedFalse(variante))
                .thenReturn(List.of(lote));

        // Execute
        List<VarianteConStockDTO> result = varianteService.obtenerVariantesConBajoStock();

        // Verify - should not return variants with sufficient stock
        assertTrue(result.isEmpty());
    }
}