package com.encomiendas.logistica.service;

import java.util.List;

import com.encomiendas.logistica.dto.VehiculoDto;
import com.encomiendas.logistica.model.Vehiculo;

public interface VehiculoService {

    VehiculoDto.Respuesta crear(VehiculoDto.Guardar datos);

    /** Todos los vehículos, o solo los de un estado si {@code estado} no es null. */
    List<VehiculoDto.Respuesta> listar(Vehiculo.Estado estado);

    VehiculoDto.Respuesta buscarPorId(Long id);

    VehiculoDto.Respuesta actualizar(Long id, VehiculoDto.Guardar datos);

    VehiculoDto.Respuesta cambiarEstado(Long id, VehiculoDto.CambioEstado datos);

    void eliminar(Long id);
}
