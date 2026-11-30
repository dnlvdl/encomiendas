package com.encomiendas.pedidos.controller;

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

import com.encomiendas.pedidos.dto.PersonaDto;
import com.encomiendas.pedidos.service.PersonaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/personas")
public class PersonaController {

    private final PersonaService personaService;

    public PersonaController(PersonaService personaService) {
        this.personaService = personaService;
    }

    @PostMapping
    public ResponseEntity<PersonaDto.Respuesta> crear(@Valid @RequestBody PersonaDto.Guardar datos) {
        PersonaDto.Respuesta creada = personaService.crear(datos);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creada.id()).toUri();
        return ResponseEntity.created(ubicacion).body(creada);
    }

    @GetMapping
    public List<PersonaDto.Respuesta> listar() {
        return personaService.listar();
    }

    @GetMapping("/{id}")
    public PersonaDto.Respuesta buscarPorId(@PathVariable Long id) {
        return personaService.buscarPorId(id);
    }

    @PutMapping("/{id}")
    public PersonaDto.Respuesta actualizar(@PathVariable Long id, @Valid @RequestBody PersonaDto.Guardar datos) {
        return personaService.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        personaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
