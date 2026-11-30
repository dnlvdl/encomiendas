package com.encomiendas.logistica.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.encomiendas.logistica.dto.AsignacionDto;
import com.encomiendas.logistica.model.Asignacion;
import com.encomiendas.logistica.service.AsignacionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/asignaciones")
public class AsignacionController {

    private final AsignacionService asignacionService;

    public AsignacionController(AsignacionService asignacionService) {
        this.asignacionService = asignacionService;
    }

    @PostMapping
    public ResponseEntity<AsignacionDto.Respuesta> crear(@Valid @RequestBody AsignacionDto.Crear datos) {
        AsignacionDto.Respuesta creada = asignacionService.crear(datos);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creada.id()).toUri();
        return ResponseEntity.created(ubicacion).body(creada);
    }

    @GetMapping
    public List<AsignacionDto.Respuesta> listar(@RequestParam(required = false) Asignacion.Estado estado) {
        return asignacionService.listar(estado);
    }

    @GetMapping("/{id}")
    public AsignacionDto.Respuesta buscarPorId(@PathVariable Long id) {
        return asignacionService.buscarPorId(id);
    }

    @PatchMapping("/{id}/estado")
    public AsignacionDto.Respuesta cambiarEstado(@PathVariable Long id,
                                                 @Valid @RequestBody AsignacionDto.CambioEstado datos) {
        return asignacionService.cambiarEstado(id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        asignacionService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
