package com.encomiendas.pedidos.evento;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Envía el evento a la cola recién cuando la transacción se confirmó en SQL Server.
 * Así nunca se notifica un cambio que después se deshizo, y una falla de la cola
 * no revierte la operación del cliente (el pedido ya quedó guardado).
 */
@Component
public class PedidoEventoListener {

    private static final Logger log = LoggerFactory.getLogger(PedidoEventoListener.class);

    private final PublicadorEventos publicador;

    public PedidoEventoListener(PublicadorEventos publicador) {
        this.publicador = publicador;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alConfirmar(PedidoEvento evento) {
        try {
            publicador.publicar(evento);
        } catch (RuntimeException e) {
            log.error("No se pudo publicar el evento {} del pedido {}: {}",
                    evento.tipo(), evento.codigoSeguimiento(), e.getMessage());
        }
    }
}
