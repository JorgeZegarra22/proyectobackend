package com.grupo8.petshop;

import com.grupo8.petshop.dto.utils.VarianteConStockDTO;
import com.grupo8.petshop.entity.*;
import com.grupo8.petshop.repository.*;
import com.grupo8.petshop.service.imp.VarianteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class VarianteServiceStockTest {

    @Mock
    private IVarianteRepository varianteRepository;

    @Mock
    private ILoteRepository loteRepository;

    @Mock
    private IProductoRepository productoRepository;
    @Mock
    private IColorRepository colorRepository;
    @Mock
    private ITallaRepository tallaRepository;
    @Mock
    private IPesoRepository pesoRepository;
    @Mock
    private IDetallePedidoRepository detallePedidoRepository;

    private VarianteService varianteService;

    @BeforeEach
    void setUp() {
        varianteService = new VarianteService(varianteRepository, loteRepository);

        ReflectionTestUtils.setField(varianteService, "loteRepository", loteRepository);
        ReflectionTestUtils.setField(varianteService, "productoRepository", productoRepository);
    }

    @Test
    public void testAlertaStockCritico() {
        Producto producto = new Producto();
        producto.setProductoId(1L);
        producto.setNombre("Comida Premium para Perros");

        Variante variante = Variante.builder()
                .varianteId(1L)
                .producto(producto)
                .stockMinimo(10)
                .isDeleted(false)
                .build();

        Lote loteUtil = new Lote(1L, null, variante, null, LocalDate.now().plusDays(30), 5, false);
        Lote loteVencido = new Lote(2L, null, variante, LocalDate.now().minusDays(1), LocalDate.now().minusDays(60), 3, false);

        when(varianteRepository.findAll()).thenReturn(List.of(variante));
        when(loteRepository.findByVarianteAndIsDeletedFalse(variante))
                .thenReturn(List.of(loteUtil, loteVencido));

        List<VarianteConStockDTO> result = varianteService.obtenerVariantesConBajoStock();

        assertNotNull(result);
        assertEquals(1, result.size());

        VarianteConStockDTO dto = result.get(0);
        assertEquals(1L, dto.getVarianteId());
        assertEquals(5, dto.getStockUtil());
        assertEquals(3, dto.getStockVencido());
        assertEquals(10, dto.getStockMinimo());
        assertFalse(dto.isSinLotes());
    }


}