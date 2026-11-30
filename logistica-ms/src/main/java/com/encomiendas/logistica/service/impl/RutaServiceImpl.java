package com.encomiendas.logistica.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.encomiendas.logistica.dto.RutaDto;
import com.encomiendas.logistica.exception.ConflictoException;
import com.encomiendas.logistica.exception.RecursoNoEncontradoException;
import com.encomiendas.logistica.model.Ruta;
import com.encomiendas.logistica.repository.AsignacionRepository;
import com.encomiendas.logistica.repository.RutaRepository;
import com.encomiendas.logistica.service.RutaService;

@Service
public class RutaServiceImpl implements RutaService {

    private final RutaRepository rutaRepository;
    private final AsignacionRepository asignacionRepository;

    public RutaServiceImpl(RutaRepository rutaRepository, AsignacionRepository asignacionRepository) {
        this.rutaRepository = rutaRepository;
        this.asignacionRepository = asignacionRepository;
    }

    @Override
    @Transactional
    public RutaDto.Respuesta crear(RutaDto.Guardar datos) {
        if (rutaRepository.findByNombre(datos.nombre()).isPresent()) {
            throw new ConflictoException("Ya existe una ruta llamada " + datos.nombre());
        }
        Ruta ruta = rutaRepository.save(new Ruta(datos.nombre(), datos.comunaId()));
        return RutaDto.Respuesta.desde(ruta);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RutaDto.Respuesta> listar() {
        return rutaRepository.findAll().stream().map(RutaDto.Respuesta::desde).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RutaDto.Respuesta buscarPorId(Long id) {
        return RutaDto.Respuesta.desde(buscar(id));
    }

    @Override
    @Transactional
    public RutaDto.Respuesta actualizar(Long id, RutaDto.Guardar datos) {
        Ruta ruta = buscar(id);
        rutaRepository.findByNombre(datos.nombre())
                .filter(otra -> !otra.getId().equals(id))
                .ifPresent(otra -> {
                    throw new ConflictoException("Ya existe otra ruta llamada " + datos.nombre());
                });
        ruta.actualizar(datos.nombre(), datos.comunaId());
        return RutaDto.Respuesta.desde(ruta);
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        Ruta ruta = buscar(id);
        if (asignacionRepository.existsByRutaId(id)) {
            throw new ConflictoException("La ruta " + ruta.getNombre()
                    + " tiene asignaciones registradas y no se puede eliminar");
        }
        rutaRepository.delete(ruta);
    }

    private Ruta buscar(Long id) {
        return rutaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Ruta", id));
    }
}
