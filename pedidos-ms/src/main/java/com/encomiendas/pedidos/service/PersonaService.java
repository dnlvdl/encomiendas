package com.encomiendas.pedidos.service;

import java.util.List;

import com.encomiendas.pedidos.dto.PersonaDto;

/**
 * Casos de uso de personas (remitentes y destinatarios).
 */
public interface PersonaService {

    PersonaDto.Respuesta crear(PersonaDto.Guardar datos);

    List<PersonaDto.Respuesta> listar();

    PersonaDto.Respuesta buscarPorId(Long id);

    PersonaDto.Respuesta actualizar(Long id, PersonaDto.Guardar datos);

    void eliminar(Long id);
}
