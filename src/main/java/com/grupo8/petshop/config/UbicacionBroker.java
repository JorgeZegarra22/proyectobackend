package com.grupo8.petshop.config;

import com.grupo8.petshop.service.imp.UbicacionEntregaService.Actualizada;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class UbicacionBroker {
    private final SimpMessagingTemplate mensajes;

    @TransactionalEventListener
    public void publicar(Actualizada cambio) {
        mensajes.convertAndSend(cambio.destino(), cambio.ubicacion());
    }
}
