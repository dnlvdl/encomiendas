package com.encomiendas.pedidos.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.encomiendas.pedidos.dto.PersonaDto;
import com.encomiendas.pedidos.exception.ConflictoException;
import com.encomiendas.pedidos.exception.RecursoNoEncontradoException;
import com.encomiendas.pedidos.model.Persona;
import com.encomiendas.pedidos.repository.PedidoRepository;
import com.encomiendas.pedidos.repository.PersonaRepository;
import com.encomiendas.pedidos.service.PersonaService;

@Service
public class PersonaServiceImpl implements PersonaService {

    private final PersonaRepository personaRepository;
    private final PedidoRepository pedidoRepository;

    public PersonaServiceImpl(PersonaRepository personaRepository, PedidoRepository pedidoRepository) {
        this.personaRepository = personaRepository;
        this.pedidoRepository = pedidoRepository;
    }

    @Override
    @Transactional
    public PersonaDto.Respuesta crear(PersonaDto.Guardar datos) {
        if (personaRepository.findByRut(datos.rut()).isPresent()) {
            throw new ConflictoException("Ya existe una persona con rut " + datos.rut());
        }
        Persona persona = personaRepository.save(new Persona(datos.rut(), datos.dv(), datos.primerNombre(),
                datos.segundoNombre(), datos.primerApellido(), datos.segundoApellido(),
                datos.celular(), datos.correo()));
        return PersonaDto.Respuesta.desde(persona);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PersonaDto.Respuesta> listar() {
        return personaRepository.findAll().stream().map(PersonaDto.Respuesta::desde).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PersonaDto.Respuesta buscarPorId(Long id) {
        return PersonaDto.Respuesta.desde(buscar(id));
    }

    @Override
    @Transactional
    public PersonaDto.Respuesta actualizar(Long id, PersonaDto.Guardar datos) {
        Persona persona = buscar(id);
        personaRepository.findByRut(datos.rut())
                .filter(otra -> !otra.getId().equals(id))
                .ifPresent(otra -> {
                    throw new ConflictoException("Ya existe otra persona con rut " + datos.rut());
                });

        persona.setRut(datos.rut());
        persona.setDv(datos.dv());
        persona.setPrimerNombre(datos.primerNombre());
        persona.setSegundoNombre(datos.segundoNombre());
        persona.setPrimerApellido(datos.primerApellido());
        persona.setSegundoApellido(datos.segundoApellido());
        persona.setCelular(datos.celular());
        persona.setCorreo(datos.correo());
        return PersonaDto.Respuesta.desde(persona);
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        Persona persona = buscar(id);
        if (pedidoRepository.existsByRemitenteIdOrDestinatarioId(id, id)) {
            throw new ConflictoException("La persona " + id + " tiene pedidos asociados y no se puede eliminar");
        }
        personaRepository.delete(persona);
    }

    private Persona buscar(Long id) {
        return personaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Persona", id));
    }
}
