package com.grupo8.petshop.controller;

import com.grupo8.petshop.dto.entidades.LoteInventarioDTO;
import com.grupo8.petshop.dto.entidades.PedidoEnvioDTO;
import com.grupo8.petshop.service.imp.EnviosService;
import com.grupo8.petshop.repository.ILoteRepository;
import com.grupo8.petshop.util.Paginacion;
import com.grupo8.petshop.util.EstadoPedido;
import com.grupo8.petshop.util.ModoEntrega;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;


@RestController
@RequiredArgsConstructor
public class InventarioController {
    private final ILoteRepository lotes;
    private final EnviosService envios;

    @GetMapping("/inventario/lotes")
    public PagedModel<LoteInventarioDTO> consultarInventario(
            @RequestParam(defaultValue = "") String q,
            @PageableDefault(size = Paginacion.TAMANO_PREDETERMINADO) Pageable pageable) {
        var texto = q.strip();
        if (texto.length() > 120) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La búsqueda admite hasta 120 caracteres.");
        }
        return new PagedModel<>(lotes.consultarInventario(texto, numeroLote(texto), Paginacion.limitar(pageable)));
    }

    private Long numeroLote(String texto) {
        var numero = texto.startsWith("#") ? texto.substring(1).strip() : texto;
        if (!numero.matches("[0-9]{1,19}")) {
            return null;
        }
        try {
            return Long.valueOf(numero);
        } catch (NumberFormatException fueraDeRango) {
            return null;
        }
    }

    @PatchMapping("/inventario/lotes/{id}/stock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void actualizarStock(@PathVariable Long id, @Valid @RequestBody CambioStock cambio) {
        if (lotes.actualizarStock(id, cambio.stockAnterior(), cambio.stock()) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El lote cambió. Actualiza el inventario.");
        }
    }

    @GetMapping("/pedido/gestion")
    public PagedModel<PedidoEnvioDTO> gestion(@RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) EstadoPedido estado,
            @PageableDefault(size = Paginacion.TAMANO_PREDETERMINADO) Pageable pageable) {
        return new PagedModel<>(envios.gestion(Paginacion.limitar(pageable), q, estado));
    }

    @GetMapping("/pedido/envios")
    public PagedModel<PedidoEnvioDTO> consultarEnvios(
            @RequestParam(defaultValue = "false") boolean enCamino,
            @RequestParam(required = false) ModoEntrega modo,
            @PageableDefault(size = Paginacion.TAMANO_PREDETERMINADO) Pageable pageable) {
        return new PagedModel<>(envios.consultar(Paginacion.limitar(pageable), enCamino, modo));
    }

    public record CambioStock(@NotNull @PositiveOrZero Integer stockAnterior,
                              @NotNull @PositiveOrZero Integer stock) {}
}
