package com.encomiendas.pedidos.evento;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Publicador para entornos sin cola (local, docker compose): solo deja el evento en el log.
 */
public class PublicadorLog implements PublicadorEventos {

    private static final Logger log = LoggerFactory.getLogger(PublicadorLog.class);

    @Override
    public void publicar(PedidoEvento evento) {
        log.info("[sin cola configurada] Evento: {}", evento.aJson());
    }
}
