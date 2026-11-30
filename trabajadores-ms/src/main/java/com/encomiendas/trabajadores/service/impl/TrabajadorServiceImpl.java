package com.encomiendas.trabajadores.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.encomiendas.trabajadores.dto.TrabajadorDto;
import com.encomiendas.trabajadores.exception.ConflictoException;
import com.encomiendas.trabajadores.exception.RecursoNoEncontradoException;
import com.encomiendas.trabajadores.exception.SolicitudInvalidaException;
import com.encomiendas.trabajadores.model.Trabajador;
import com.encomiendas.trabajadores.repository.TrabajadorRepository;
import com.encomiendas.trabajadores.service.TrabajadorService;

@Service
public class TrabajadorServiceImpl implements TrabajadorService {

    private final TrabajadorRepository trabajadorRepository;
    private final Long cargoConductorId;

    public TrabajadorServiceImpl(TrabajadorRepository trabajadorRepository,
                                 @Value("${trabajadores.cargo.conductor-id}") Long cargoConductorId) {
        this.trabajadorRepository = trabajadorRepository;
        this.cargoConductorId = cargoConductorId;
    }

    @Override
    @Transactional
    public TrabajadorDto.Respuesta crear(TrabajadorDto.Guardar datos) {
        if (trabajadorRepository.findByRut(datos.rut()).isPresent()) {
            throw new ConflictoException("Ya existe un trabajador con rut " + datos.rut());
        }
        String licencia = licenciaSegunCargo(datos);

        Trabajador trabajador = trabajadorRepository.save(new Trabajador(
                datos.rut(), datos.dv().toUpperCase(), datos.primerNombre(), datos.segundoNombre(),
                datos.primerApellido(), datos.segundoApellido(), datos.celular(),
                datos.correo(), datos.cargoId(), datos.fechaIngreso(), licencia));
        return TrabajadorDto.Respuesta.desde(trabajador);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrabajadorDto.Respuesta> listar() {
        return trabajadorRepository.findAll().stream()
                .map(TrabajadorDto.Respuesta::desde)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TrabajadorDto.Respuesta buscarPorId(Long id) {
        return TrabajadorDto.Respuesta.desde(buscar(id));
    }

    @Override
    @Transactional
    public TrabajadorDto.Respuesta actualizar(Long id, TrabajadorDto.Guardar datos) {
        Trabajador trabajador = buscar(id);
        trabajadorRepository.findByRut(datos.rut())
                .filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> {
                    throw new ConflictoException("Ya existe otro trabajador con rut " + datos.rut());
                });
        String licencia = licenciaSegunCargo(datos);

        trabajador.actualizar(datos.rut(), datos.dv().toUpperCase(), datos.primerNombre(), datos.segundoNombre(),
                datos.primerApellido(), datos.segundoApellido(), datos.celular(), datos.correo(),
                datos.cargoId(), datos.fechaIngreso(), licencia);
        return TrabajadorDto.Respuesta.desde(trabajador);
    }

    @Override
    @Transactional
    public TrabajadorDto.Respuesta alternarActivo(Long id) {
        Trabajador trabajador = buscar(id);
        trabajador.setActivo(!trabajador.isActivo());
        return TrabajadorDto.Respuesta.desde(trabajador);
    }

    // Borrar: la fila se elimina de la tabla.
    @Override
    @Transactional
    public void borrar(Long id) {
        trabajadorRepository.delete(buscar(id));
    }

    // Conductor: la licencia es obligatoria. Administrativo: no se pide y queda vacía.
    private String licenciaSegunCargo(TrabajadorDto.Guardar datos) {
        boolean esConductor = cargoConductorId.equals(datos.cargoId());
        if (esConductor && (datos.licencia() == null || datos.licencia().isBlank())) {
            throw new SolicitudInvalidaException("Los conductores deben tener número de licencia");
        }
        return esConductor ? datos.licencia() : null;
    }

    private Trabajador buscar(Long id) {
        return trabajadorRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Trabajador", id));
    }
}
