package com.grupo8.petshop;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.grupo8.petshop.dto.entidades.LoteDTO;
import com.grupo8.petshop.entity.Compra;
import com.grupo8.petshop.entity.Lote;
import com.grupo8.petshop.entity.Variante;
import com.grupo8.petshop.repository.ICompraRepository;
import com.grupo8.petshop.repository.ILoteRepository;
import com.grupo8.petshop.repository.IVarianteRepository;
import com.grupo8.petshop.service.imp.LoteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
public class LoteServiceTest {

    @Mock
    private ILoteRepository loteRepository;

    @Mock
    private ICompraRepository compraRepository;

    @Mock
    private IVarianteRepository varianteRepository;

    @InjectMocks
    private LoteService loteService;

    private LoteDTO loteDTO;
    private Variante varianteMock;
    private Compra compraMock;
    private Lote loteMock;

    @BeforeEach
    void setUp() {
        // Configuración común para todas las pruebas
        loteDTO = new LoteDTO();
        loteDTO.setVarianteId(1L);
        loteDTO.setCompraId(1L);
        loteDTO.setStock(10);
        loteDTO.setFechaFabricacion(null);
        loteDTO.setFechaVencimiento(null);
        loteDTO.setDeleted(false);

        varianteMock = new Variante();
        compraMock = new Compra();
        loteMock = new Lote();

        // Configuración segura de los repositorios mockeados
        ReflectionTestUtils.setField(loteService, "compraRepository", compraRepository);
        ReflectionTestUtils.setField(loteService, "varianteRepository", varianteRepository);
    }

    @Test
    public void testCrearLote_Exitoso() {
        when(compraRepository.findById(1L)).thenReturn(Optional.of(compraMock));
        when(varianteRepository.findById(1L)).thenReturn(Optional.of(varianteMock));
        when(loteRepository.save(any(Lote.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Lote resultado = loteService.createLote(loteDTO);

        assertNotNull(resultado);
        verify(compraRepository).findById(1L);
        verify(varianteRepository).findById(1L);
        verify(loteRepository).save(any(Lote.class));
    }

    @Test
    public void testBuscarPorId_Existente() {
        // Configurar mock
        when(loteRepository.findById(1L)).thenReturn(Optional.of(loteMock));

        // Ejecutar y verificar
        Optional<Lote> resultado = loteService.searchForId(1L);
        assertTrue(resultado.isPresent());
    }

    @Test
    public void testCrearLote_CompraNoExiste() {
        when(compraRepository.findById(1L)).thenReturn(Optional.empty());

        Exception exception = assertThrows(RuntimeException.class, () -> loteService.createLote(loteDTO));
        assertEquals("Compra no encontrada", exception.getMessage());
        verify(compraRepository).findById(1L);
        verifyNoInteractions(varianteRepository);
        verifyNoInteractions(loteRepository);
    }

    @Test
    public void testCrearLote_VarianteNoExiste() {
        when(compraRepository.findById(1L)).thenReturn(Optional.of(compraMock));
        when(varianteRepository.findById(1L)).thenReturn(Optional.empty());

        Exception exception = assertThrows(RuntimeException.class, () -> loteService.createLote(loteDTO));
        assertEquals("Variante no encontrada", exception.getMessage());
        verify(compraRepository).findById(1L);
        verify(varianteRepository).findById(1L);
        verifyNoInteractions(loteRepository);
    }

    @Test
    public void testSearchAll() {
        when(loteRepository.findAll()).thenReturn(List.of(loteMock));

        List<Lote> resultado = loteService.searchAll();
        assertFalse(resultado.isEmpty());
        verify(loteRepository).findAll();
    }

    @Test
    public void testUpdateLote() {
        Lote loteExistente = new Lote();
        when(loteRepository.findById(1L)).thenReturn(Optional.of(loteExistente));
        when(varianteRepository.findById(1L)).thenReturn(Optional.of(varianteMock));
        when(compraRepository.findById(1L)).thenReturn(Optional.of(compraMock));

        loteService.updateLote(1L, loteDTO);

        verify(loteRepository).save(any(Lote.class));
    }
}