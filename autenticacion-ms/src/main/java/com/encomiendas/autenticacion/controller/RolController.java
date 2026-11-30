package com.encomiendas.autenticacion.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.encomiendas.autenticacion.dto.RolDto;
import com.encomiendas.autenticacion.service.RolService;

// Los roles y permisos son datos maestros (se cargan por SQL): solo se exponen para consulta.
@RestController
@RequestMapping("/api/v1/roles")
public class RolController {

    private final RolService rolService;

    public RolController(RolService rolService) {
        this.rolService = rolService;
    }

    @GetMapping
    public List<RolDto.Respuesta> listar() {
        return rolService.listar();
    }
}
