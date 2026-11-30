package com.encomiendas.logistica.controller;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.encomiendas.logistica.dto.VehiculoDto;
import com.encomiendas.logistica.model.Vehiculo;
import com.encomiendas.logistica.service.VehiculoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/vehiculos")
public class VehiculoController {

    private final VehiculoService vehiculoService;

    public VehiculoController(VehiculoService vehiculoService) {
        this.vehiculoService = vehiculoService;
    }

    @PostMapping
    public ResponseEntity<VehiculoDto.Respuesta> crear(@Valid @RequestBody VehiculoDto.Guardar datos) {
        VehiculoDto.Respuesta creado = vehiculoService.crear(datos);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.id()).toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    @GetMapping
    public List<VehiculoDto.Respuesta> listar(@RequestParam(required = false) Vehiculo.Estado estado) {
        return vehiculoService.listar(estado);
    }

    @GetMapping("/{id}")
    public VehiculoDto.Respuesta buscarPorId(@PathVariable Long id) {
        return vehiculoService.buscarPorId(id);
    }

    @PutMapping("/{id}")
    public VehiculoDto.Respuesta actualizar(@PathVariable Long id, @Valid @RequestBody VehiculoDto.Guardar datos) {
        return vehiculoService.actualizar(id, datos);
    }

    @PatchMapping("/{id}/estado")
    public VehiculoDto.Respuesta cambiarEstado(@PathVariable Long id,
                                               @Valid @RequestBody VehiculoDto.CambioEstado datos) {
        return vehiculoService.cambiarEstado(id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        vehiculoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
