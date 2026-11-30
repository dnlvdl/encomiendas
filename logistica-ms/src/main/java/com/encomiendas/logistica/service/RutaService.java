package com.encomiendas.logistica.service;

import java.util.List;

import com.encomiendas.logistica.dto.RutaDto;

public interface RutaService {

    RutaDto.Respuesta crear(RutaDto.Guardar datos);

    List<RutaDto.Respuesta> listar();

    RutaDto.Respuesta buscarPorId(Long id);

    RutaDto.Respuesta actualizar(Long id, RutaDto.Guardar datos);

    void eliminar(Long id);
}
