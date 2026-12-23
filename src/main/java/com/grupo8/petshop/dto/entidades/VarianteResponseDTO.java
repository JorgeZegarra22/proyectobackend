package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.entity.Variante;

import java.util.List;

public record VarianteResponseDTO(
        Long varianteId,
        ProductoResponseDTO producto,
        ColorDTO color,
        TallaDTO talla,
        PesoDTO peso,
        float precioOriginal,
        float precioOferta,
        int stockMinimo,
        List<ImagenDTO> imagenes,
        boolean deleted
) {
    public static VarianteResponseDTO desde(Variante variante) {
        return new VarianteResponseDTO(
                variante.getVarianteId(),
                ProductoResponseDTO.desde(variante.getProducto()),
                ColorDTO.desde(variante.getColor()),
                TallaDTO.desde(variante.getTalla()),
                PesoDTO.desde(variante.getPeso()),
                variante.getPrecioOriginal(),
                variante.getPrecioOferta(),
                variante.getStockMinimo(),
                variante.getImagenes().stream().map(ImagenDTO::desde).toList(),
                variante.isDeleted()
        );
    }
}
