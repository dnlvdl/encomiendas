package com.encomiendas.logistica.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.encomiendas.logistica.dto.AsignacionDto;
import com.encomiendas.logistica.exception.ConflictoException;
import com.encomiendas.logistica.exception.RecursoNoEncontradoException;
import com.encomiendas.logistica.exception.SolicitudInvalidaException;
import com.encomiendas.logistica.model.Asignacion;
import com.encomiendas.logistica.model.Ruta;
import com.encomiendas.logistica.model.Vehiculo;
import com.encomiendas.logistica.repository.AsignacionRepository;
import com.encomiendas.logistica.repository.RutaRepository;
import com.encomiendas.logistica.repository.VehiculoRepository;
import com.encomiendas.logistica.service.AsignacionService;

@Service
public class AsignacionServiceImpl implements AsignacionService {

    private final AsignacionRepository asignacionRepository;
    private final VehiculoRepository vehiculoRepository;
    private final RutaRepository rutaRepository;

    public AsignacionServiceImpl(AsignacionRepository asignacionRepository,
                                 VehiculoRepository vehiculoRepository,
                                 RutaRepository rutaRepository) {
        this.asignacionRepository = asignacionRepository;
        this.vehiculoRepository = vehiculoRepository;
        this.rutaRepository = rutaRepository;
    }

    @Override
    @Transactional
    public AsignacionDto.Respuesta crear(AsignacionDto.Crear datos) {
        if (asignacionRepository.findByPedidoIdAndEstado(datos.pedidoId(), Asignacion.Estado.ACTIVA).isPresent()) {
            throw new ConflictoException("El pedido " + datos.pedidoId() + " ya tiene una asignación activa");
        }

        Vehiculo vehiculo = vehiculoRepository.findById(datos.vehiculoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Vehículo", datos.vehiculoId()));
        Ruta ruta = rutaRepository.findById(datos.rutaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Ruta", datos.rutaId()));

        if (vehiculo.getEstado() != Vehiculo.Estado.DISPONIBLE) {
            throw new ConflictoException("El vehículo " + vehiculo.getPatente() + " no está DISPONIBLE");
        }
        if (asignacionRepository.existsByVehiculoIdAndEstado(vehiculo.getId(), Asignacion.Estado.ACTIVA)) {
            throw new ConflictoException("El vehículo " + vehiculo.getPatente() + " ya tiene una asignación activa");
        }
        if (datos.pesoKg().compareTo(vehiculo.getCapacidadKg()) > 0) {
            throw new SolicitudInvalidaException("El peso " + datos.pesoKg()
                    + " kg supera la capacidad del vehículo (" + vehiculo.getCapacidadKg() + " kg)");
        }

        Asignacion asignacion = asignacionRepository.save(
                new Asignacion(datos.pedidoId(), vehiculo, ruta, datos.conductorId()));
        return AsignacionDto.Respuesta.desde(asignacion);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AsignacionDto.Respuesta> listar(Asignacion.Estado estado) {
        List<Asignacion> asignaciones = (estado == null)
                ? asignacionRepository.findAll()
                : asignacionRepository.findByEstado(estado);
        return asignaciones.stream().map(AsignacionDto.Respuesta::desde).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AsignacionDto.Respuesta buscarPorId(Long id) {
        return AsignacionDto.Respuesta.desde(buscar(id));
    }

    // Solo una asignación ACTIVA puede cerrarse, y solo hacia FINALIZADA o CANCELADA.
    @Override
    @Transactional
    public AsignacionDto.Respuesta cambiarEstado(Long id, AsignacionDto.CambioEstado datos) {
        Asignacion asignacion = buscar(id);
        if (asignacion.getEstado() != Asignacion.Estado.ACTIVA) {
            throw new ConflictoException("La asignación " + id + " ya está " + asignacion.getEstado());
        }
        if (datos.estado() == Asignacion.Estado.ACTIVA) {
            throw new SolicitudInvalidaException("El nuevo estado debe ser FINALIZADA o CANCELADA");
        }
        asignacion.setEstado(datos.estado());
        return AsignacionDto.Respuesta.desde(asignacion);
    }

    // Una asignación ACTIVA primero se cancela; así no queda un vehículo "ocupado" sin registro.
    @Override
    @Transactional
    public void eliminar(Long id) {
        Asignacion asignacion = buscar(id);
        if (asignacion.getEstado() == Asignacion.Estado.ACTIVA) {
            throw new ConflictoException("No se puede eliminar una asignación ACTIVA; cancélela primero");
        }
        asignacionRepository.delete(asignacion);
    }

    private Asignacion buscar(Long id) {
        return asignacionRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Asignación", id));
    }
}
