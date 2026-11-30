package com.encomiendas.autenticacion.service;

import java.util.List;

import com.encomiendas.autenticacion.dto.UsuarioDto;

public interface UsuarioService {

    UsuarioDto.Respuesta crear(UsuarioDto.Crear datos);

    List<UsuarioDto.Respuesta> listar();

    UsuarioDto.Respuesta buscarPorId(Long id);

    UsuarioDto.Respuesta actualizar(Long id, UsuarioDto.Actualizar datos);

    /** Invierte el estado: un usuario inactivo no puede iniciar sesión. */
    UsuarioDto.Respuesta alternarActivo(Long id);

    void eliminar(Long id);
}
