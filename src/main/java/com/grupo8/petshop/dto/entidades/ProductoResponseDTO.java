package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.entity.Producto;

import java.util.List;

public record ProductoResponseDTO(
        Long productoId,
        String nombre,
        String descripcion,
        EspecieDTO especie,
        MarcaDTO marca,
        CategoriaDTO categoria,
        List<EtiquetaDTO> etiquetas,
        boolean deleted
) {
    public static ProductoResponseDTO desde(Producto producto) {
        return new ProductoResponseDTO(
                producto.getProductoId(),
                producto.getNombre(),
                producto.getDescripcion(),
                EspecieDTO.desde(producto.getEspecie()),
                MarcaDTO.desde(producto.getMarca()),
                CategoriaDTO.desde(producto.getCategoria()),
                producto.getEtiquetas().stream().map(EtiquetaDTO::desde).toList(),
                producto.isDeleted()
        );
    }
}
