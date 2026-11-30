package com.encomiendas.pedidos.evento;

import java.time.LocalDateTime;

import com.encomiendas.pedidos.model.Pedido;

/**
 * Evento de dominio que se publica en la cola cuando un pedido se crea o cambia de estado.
 * Lo consume la función Lambda "notificador".
 */
public record PedidoEvento(
        Tipo tipo,
        Long pedidoId,
        String codigoSeguimiento,
        Pedido.Estado estadoAnterior,
        Pedido.Estado estadoNuevo,
        LocalDateTime fecha) {

    public enum Tipo { PEDIDO_CREADO, PEDIDO_ESTADO_CAMBIADO }

    public static PedidoEvento creado(Pedido pedido) {
        return new PedidoEvento(Tipo.PEDIDO_CREADO, pedido.getId(), pedido.getCodigoSeguimiento(),
                null, pedido.getEstado(), LocalDateTime.now());
    }

    public static PedidoEvento cambioDeEstado(Pedido pedido, Pedido.Estado anterior) {
        return new PedidoEvento(Tipo.PEDIDO_ESTADO_CAMBIADO, pedido.getId(), pedido.getCodigoSeguimiento(),
                anterior, pedido.getEstado(), LocalDateTime.now());
    }

    /** JSON del mensaje. Se arma a mano: todos los campos son números, códigos o enums (sin caracteres especiales). */
    public String aJson() {
        return "{"
                + "\"tipo\":\"" + tipo + "\","
                + "\"pedidoId\":" + pedidoId + ","
                + "\"codigoSeguimiento\":\"" + codigoSeguimiento + "\","
                + "\"estadoAnterior\":" + (estadoAnterior == null ? "null" : "\"" + estadoAnterior + "\"") + ","
                + "\"estadoNuevo\":\"" + estadoNuevo + "\","
                + "\"fecha\":\"" + fecha + "\""
                + "}";
    }
}
