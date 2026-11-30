package com.encomiendas.autenticacion.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.encomiendas.autenticacion.dto.UsuarioDto;
import com.encomiendas.autenticacion.service.UsuarioService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping
    public ResponseEntity<UsuarioDto.Respuesta> crear(@Valid @RequestBody UsuarioDto.Crear datos) {
        UsuarioDto.Respuesta creado = usuarioService.crear(datos);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.id()).toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    @GetMapping
    public List<UsuarioDto.Respuesta> listar() {
        return usuarioService.listar();
    }

    @GetMapping("/{id}")
    public UsuarioDto.Respuesta buscarPorId(@PathVariable Long id) {
        return usuarioService.buscarPorId(id);
    }

    @PutMapping("/{id}")
    public UsuarioDto.Respuesta actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioDto.Actualizar datos) {
        return usuarioService.actualizar(id, datos);
    }

    // Sin body: cada llamada invierte el estado activo del usuario.
    @PatchMapping("/{id}/activo")
    public UsuarioDto.Respuesta alternarActivo(@PathVariable Long id) {
        return usuarioService.alternarActivo(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        usuarioService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
