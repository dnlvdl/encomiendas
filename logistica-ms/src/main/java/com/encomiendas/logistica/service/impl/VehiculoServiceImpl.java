package com.encomiendas.logistica.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.encomiendas.logistica.dto.VehiculoDto;
import com.encomiendas.logistica.exception.ConflictoException;
import com.encomiendas.logistica.exception.RecursoNoEncontradoException;
import com.encomiendas.logistica.model.Asignacion;
import com.encomiendas.logistica.model.Vehiculo;
import com.encomiendas.logistica.repository.AsignacionRepository;
import com.encomiendas.logistica.repository.VehiculoRepository;
import com.encomiendas.logistica.service.VehiculoService;

@Service
public class VehiculoServiceImpl implements VehiculoService {

    private final VehiculoRepository vehiculoRepository;
    private final AsignacionRepository asignacionRepository;

    public VehiculoServiceImpl(VehiculoRepository vehiculoRepository, AsignacionRepository asignacionRepository) {
        this.vehiculoRepository = vehiculoRepository;
        this.asignacionRepository = asignacionRepository;
    }

    @Override
    @Transactional
    public VehiculoDto.Respuesta crear(VehiculoDto.Guardar datos) {
        if (vehiculoRepository.findByPatente(datos.patente()).isPresent()) {
            throw new ConflictoException("Ya existe un vehículo con patente " + datos.patente());
        }
        Vehiculo vehiculo = vehiculoRepository.save(new Vehiculo(datos.patente(), datos.capacidadKg()));
        return VehiculoDto.Respuesta.desde(vehiculo);
    }

    @Override
    @Transactional(readOnly = true)
    public List<VehiculoDto.Respuesta> listar(Vehiculo.Estado estado) {
        List<Vehiculo> vehiculos = (estado == null)
                ? vehiculoRepository.findAll()
                : vehiculoRepository.findByEstado(estado);
        return vehiculos.stream().map(VehiculoDto.Respuesta::desde).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public VehiculoDto.Respuesta buscarPorId(Long id) {
        return VehiculoDto.Respuesta.desde(buscar(id));
    }

    @Override
    @Transactional
    public VehiculoDto.Respuesta actualizar(Long id, VehiculoDto.Guardar datos) {
        Vehiculo vehiculo = buscar(id);
        vehiculoRepository.findByPatente(datos.patente())
                .filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> {
                    throw new ConflictoException("Ya existe otro vehículo con patente " + datos.patente());
                });
        vehiculo.actualizar(datos.patente(), datos.capacidadKg());
        return VehiculoDto.Respuesta.desde(vehiculo);
    }

    // Un vehículo con una asignación ACTIVA no puede pasar a mantención.
    @Override
    @Transactional
    public VehiculoDto.Respuesta cambiarEstado(Long id, VehiculoDto.CambioEstado datos) {
        Vehiculo vehiculo = buscar(id);
        if (datos.estado() == Vehiculo.Estado.EN_MANTENCION
                && asignacionRepository.existsByVehiculoIdAndEstado(id, Asignacion.Estado.ACTIVA)) {
            throw new ConflictoException("El vehículo " + vehiculo.getPatente()
                    + " tiene una asignación activa y no puede pasar a mantención");
        }
        vehiculo.setEstado(datos.estado());
        return VehiculoDto.Respuesta.desde(vehiculo);
    }

    // No se borra un vehículo con historial de asignaciones: se perdería la trazabilidad.
    @Override
    @Transactional
    public void eliminar(Long id) {
        Vehiculo vehiculo = buscar(id);
        if (asignacionRepository.existsByVehiculoId(id)) {
            throw new ConflictoException("El vehículo " + vehiculo.getPatente()
                    + " tiene asignaciones registradas y no se puede eliminar");
        }
        vehiculoRepository.delete(vehiculo);
    }

    private Vehiculo buscar(Long id) {
        return vehiculoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Vehículo", id));
    }
}
