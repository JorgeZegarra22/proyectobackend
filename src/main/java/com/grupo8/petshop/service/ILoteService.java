package com.grupo8.petshop.service;

import com.grupo8.petshop.dto.entidades.LoteDTO;
import com.grupo8.petshop.entity.Lote;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface ILoteService {
    Lote createLote(LoteDTO loteDTO);
    Optional<Lote> searchForId(Long id);
    List<Lote> searchAll();
    Page<Lote> searchAll(Pageable pageable);
    void updateLote(Long id, LoteDTO loteDTO);
    void deleteLote(Long id);
    List<Lote> searchByVariante(Long varianteId);
    List<Lote> searchByCompra(Long compraId);
}
