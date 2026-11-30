package com.encomiendas.autenticacion.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.encomiendas.autenticacion.dto.RolDto;
import com.encomiendas.autenticacion.repository.RolRepository;
import com.encomiendas.autenticacion.service.RolService;

@Service
public class RolServiceImpl implements RolService {

    private final RolRepository rolRepository;

    public RolServiceImpl(RolRepository rolRepository) {
        this.rolRepository = rolRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RolDto.Respuesta> listar() {
        return rolRepository.findAll().stream().map(RolDto.Respuesta::desde).toList();
    }
}
