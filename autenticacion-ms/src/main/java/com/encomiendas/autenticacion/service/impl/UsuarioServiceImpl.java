package com.encomiendas.autenticacion.service.impl;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.encomiendas.autenticacion.dto.UsuarioDto;
import com.encomiendas.autenticacion.exception.ConflictoException;
import com.encomiendas.autenticacion.exception.RecursoNoEncontradoException;
import com.encomiendas.autenticacion.model.Rol;
import com.encomiendas.autenticacion.model.Usuario;
import com.encomiendas.autenticacion.repository.RolRepository;
import com.encomiendas.autenticacion.repository.UsuarioRepository;
import com.encomiendas.autenticacion.service.UsuarioService;

@Service
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioServiceImpl(UsuarioRepository usuarioRepository,
                              RolRepository rolRepository,
                              PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public UsuarioDto.Respuesta crear(UsuarioDto.Crear datos) {
        if (usuarioRepository.findByUsername(datos.username()).isPresent()) {
            throw new ConflictoException("Ya existe un usuario con username " + datos.username());
        }
        Usuario usuario = usuarioRepository.save(new Usuario(
                datos.username(),
                passwordEncoder.encode(datos.password()),
                datos.trabajadorId(),
                buscarRoles(datos.rolesNombres())));
        return UsuarioDto.Respuesta.desde(usuario);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioDto.Respuesta> listar() {
        return usuarioRepository.findAll().stream().map(UsuarioDto.Respuesta::desde).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UsuarioDto.Respuesta buscarPorId(Long id) {
        return UsuarioDto.Respuesta.desde(buscar(id));
    }

    @Override
    @Transactional
    public UsuarioDto.Respuesta actualizar(Long id, UsuarioDto.Actualizar datos) {
        Usuario usuario = buscar(id);
        usuarioRepository.findByUsername(datos.username())
                .filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> {
                    throw new ConflictoException("Ya existe otro usuario con username " + datos.username());
                });

        usuario.actualizar(datos.username(), datos.trabajadorId(), buscarRoles(datos.rolesNombres()));
        if (datos.password() != null) {
            usuario.cambiarPassword(passwordEncoder.encode(datos.password()));
        }
        return UsuarioDto.Respuesta.desde(usuario);
    }

    @Override
    @Transactional
    public UsuarioDto.Respuesta alternarActivo(Long id) {
        Usuario usuario = buscar(id);
        usuario.setActivo(!usuario.isActivo());
        return UsuarioDto.Respuesta.desde(usuario);
    }

    // Al borrar el usuario, JPA elimina también sus filas en usuario_rol.
    @Override
    @Transactional
    public void eliminar(Long id) {
        usuarioRepository.delete(buscar(id));
    }

    private Set<Rol> buscarRoles(List<String> nombres) {
        return nombres.stream()
                .map(nombre -> rolRepository.findByNombre(nombre)
                        .orElseThrow(() -> new RecursoNoEncontradoException("Rol", nombre)))
                .collect(Collectors.toSet());
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario", id));
    }
}
