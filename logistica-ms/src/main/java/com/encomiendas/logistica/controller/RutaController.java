package com.encomiendas.logistica.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.encomiendas.logistica.dto.RutaDto;
import com.encomiendas.logistica.service.RutaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/rutas")
public class RutaController {

    private final RutaService rutaService;

    public RutaController(RutaService rutaService) {
        this.rutaService = rutaService;
    }

    @PostMapping
    public ResponseEntity<RutaDto.Respuesta> crear(@Valid @RequestBody RutaDto.Guardar datos) {
        RutaDto.Respuesta creada = rutaService.crear(datos);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creada.id()).toUri();
        return ResponseEntity.created(ubicacion).body(creada);
    }

    @GetMapping
    public List<RutaDto.Respuesta> listar() {
        return rutaService.listar();
    }

    @GetMapping("/{id}")
    public RutaDto.Respuesta buscarPorId(@PathVariable Long id) {
        return rutaService.buscarPorId(id);
    }

    @PutMapping("/{id}")
    public RutaDto.Respuesta actualizar(@PathVariable Long id, @Valid @RequestBody RutaDto.Guardar datos) {
        return rutaService.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        rutaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
