package com.encomiendas.pedidos.service;

import java.util.List;

import com.encomiendas.pedidos.dto.PedidoDto;
import com.encomiendas.pedidos.model.Pedido;

/**
 * Casos de uso de pedidos. El controller depende de esta interfaz, no de la implementación.
 */
public interface PedidoService {

    PedidoDto.Respuesta crear(PedidoDto.Crear datos);

    /** Lista todos los pedidos, o solo los de un estado si {@code estado} no es null. */
    List<PedidoDto.Respuesta> listar(Pedido.Estado estado);

    PedidoDto.Respuesta buscarPorId(Long id);

    PedidoDto.Respuesta buscarPorCodigo(String codigo);

    List<PedidoDto.HistorialRespuesta> historial(Long id);

    PedidoDto.Respuesta actualizar(Long id, PedidoDto.Actualizar datos);

    PedidoDto.Respuesta cambiarEstado(Long id, PedidoDto.CambioEstado datos);

    PedidoDto.Respuesta calificar(Long id, PedidoDto.Calificacion datos);

    void eliminar(Long id);
}
