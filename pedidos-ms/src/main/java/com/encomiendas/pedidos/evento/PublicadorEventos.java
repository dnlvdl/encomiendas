package com.encomiendas.pedidos.evento;

/**
 * Publica eventos de pedidos hacia afuera del microservicio.
 * En AWS la implementación es {@link PublicadorSqs}; en local, {@link PublicadorLog}.
 */
public interface PublicadorEventos {

    void publicar(PedidoEvento evento);
}
