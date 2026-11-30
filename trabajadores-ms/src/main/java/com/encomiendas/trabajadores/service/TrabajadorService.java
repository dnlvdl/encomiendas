package com.encomiendas.trabajadores.service;

import java.util.List;

import com.encomiendas.trabajadores.dto.TrabajadorDto;

public interface TrabajadorService {

    TrabajadorDto.Respuesta crear(TrabajadorDto.Guardar datos);

    List<TrabajadorDto.Respuesta> listar();

    TrabajadorDto.Respuesta buscarPorId(Long id);

    TrabajadorDto.Respuesta actualizar(Long id, TrabajadorDto.Guardar datos);

    /** Invierte el estado: activo pasa a inactivo y viceversa. */
    TrabajadorDto.Respuesta alternarActivo(Long id);

    void borrar(Long id);
}
