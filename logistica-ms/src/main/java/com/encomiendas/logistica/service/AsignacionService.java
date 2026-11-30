package com.encomiendas.logistica.service;

import java.util.List;

import com.encomiendas.logistica.dto.AsignacionDto;
import com.encomiendas.logistica.model.Asignacion;

public interface AsignacionService {

    AsignacionDto.Respuesta crear(AsignacionDto.Crear datos);

    /** Todas las asignaciones, o solo las de un estado si {@code estado} no es null. */
    List<AsignacionDto.Respuesta> listar(Asignacion.Estado estado);

    AsignacionDto.Respuesta buscarPorId(Long id);

    AsignacionDto.Respuesta cambiarEstado(Long id, AsignacionDto.CambioEstado datos);

    void eliminar(Long id);
}
