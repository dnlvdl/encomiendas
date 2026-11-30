package com.encomiendas.pedidos.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.encomiendas.pedidos.dto.PedidoDto;
import com.encomiendas.pedidos.evento.PedidoEvento;
import com.encomiendas.pedidos.exception.ConflictoException;
import com.encomiendas.pedidos.exception.RecursoNoEncontradoException;
import com.encomiendas.pedidos.exception.SolicitudInvalidaException;
import com.encomiendas.pedidos.model.Direccion;
import com.encomiendas.pedidos.model.HistorialEstado;
import com.encomiendas.pedidos.model.Pedido;
import com.encomiendas.pedidos.model.Persona;
import com.encomiendas.pedidos.model.Sucursal;
import com.encomiendas.pedidos.repository.DireccionRepository;
import com.encomiendas.pedidos.repository.HistorialEstadoRepository;
import com.encomiendas.pedidos.repository.PedidoRepository;
import com.encomiendas.pedidos.repository.PersonaRepository;
import com.encomiendas.pedidos.repository.SucursalRepository;
import com.encomiendas.pedidos.service.PedidoService;

@Service
public class PedidoServiceImpl implements PedidoService {

    private final PedidoRepository pedidoRepository;
    private final PersonaRepository personaRepository;
    private final SucursalRepository sucursalRepository;
    private final DireccionRepository direccionRepository;
    private final HistorialEstadoRepository historialRepository;
    private final ApplicationEventPublisher eventos;

    public PedidoServiceImpl(PedidoRepository pedidoRepository,
                             PersonaRepository personaRepository,
                             SucursalRepository sucursalRepository,
                             DireccionRepository direccionRepository,
                             HistorialEstadoRepository historialRepository,
                             ApplicationEventPublisher eventos) {
        this.pedidoRepository = pedidoRepository;
        this.personaRepository = personaRepository;
        this.sucursalRepository = sucursalRepository;
        this.direccionRepository = direccionRepository;
        this.historialRepository = historialRepository;
        this.eventos = eventos;
    }

    @Override
    @Transactional
    public PedidoDto.Respuesta crear(PedidoDto.Crear datos) {
        validarPersonasDistintas(datos.remitenteId(), datos.destinatarioId());

        Pedido pedido = new Pedido(
                generarCodigo(),
                buscarPersona(datos.remitenteId(), "Remitente"),
                buscarPersona(datos.destinatarioId(), "Destinatario"),
                buscarSucursal(datos.sucursalId()),
                buscarDireccion(datos.destinoDireccionId()),
                datos.tamano(),
                datos.pesoKg(),
                datos.esFragil(),
                datos.esRigido(),
                datos.esDelicado(),
                datos.declaracionAceptada());
        pedidoRepository.save(pedido);
        registrarHistorial(pedido, "Pedido creado");
        // Se envía a la cola SQS después del commit (ver PedidoEventoListener).
        eventos.publishEvent(PedidoEvento.creado(pedido));
        return PedidoDto.Respuesta.desde(pedido);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PedidoDto.Respuesta> listar(Pedido.Estado estado) {
        List<Pedido> pedidos = (estado == null)
                ? pedidoRepository.findAll()
                : pedidoRepository.findByEstado(estado);
        return pedidos.stream().map(PedidoDto.Respuesta::desde).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PedidoDto.Respuesta buscarPorId(Long id) {
        return PedidoDto.Respuesta.desde(buscar(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PedidoDto.Respuesta buscarPorCodigo(String codigo) {
        return pedidoRepository.findByCodigoSeguimiento(codigo)
                .map(PedidoDto.Respuesta::desde)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido", codigo));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PedidoDto.HistorialRespuesta> historial(Long id) {
        buscar(id);
        return historialRepository.findByPedidoIdOrderByFechaAsc(id).stream()
                .map(PedidoDto.HistorialRespuesta::desde)
                .toList();
    }

    @Override
    @Transactional
    public PedidoDto.Respuesta actualizar(Long id, PedidoDto.Actualizar datos) {
        Pedido pedido = buscar(id);
        if (pedido.getEstado() != Pedido.Estado.PENDIENTE_PAGO) {
            throw new ConflictoException("Solo se puede modificar un pedido en estado PENDIENTE_PAGO");
        }
        validarPersonasDistintas(datos.remitenteId(), datos.destinatarioId());

        pedido.actualizar(
                buscarPersona(datos.remitenteId(), "Remitente"),
                buscarPersona(datos.destinatarioId(), "Destinatario"),
                buscarSucursal(datos.sucursalId()),
                buscarDireccion(datos.destinoDireccionId()),
                datos.tamano(),
                datos.pesoKg(),
                datos.esFragil(),
                datos.esRigido(),
                datos.esDelicado());
        return PedidoDto.Respuesta.desde(pedido);
    }

    // Los estados avanzan de a uno: PENDIENTE_PAGO → PAGADO → ASIGNADO → EN_TRANSITO → ENTREGADO.
    @Override
    @Transactional
    public PedidoDto.Respuesta cambiarEstado(Long id, PedidoDto.CambioEstado datos) {
        Pedido pedido = buscar(id);
        Pedido.Estado actual = pedido.getEstado();
        Pedido.Estado siguiente = siguienteEstado(actual);
        if (datos.estado() != siguiente) {
            throw new ConflictoException("Transición no válida: " + actual + " → " + datos.estado()
                    + " (el siguiente estado permitido es " + siguiente + ")");
        }

        pedido.setEstado(datos.estado());
        registrarHistorial(pedido, datos.observacion());
        eventos.publishEvent(PedidoEvento.cambioDeEstado(pedido, actual));
        return PedidoDto.Respuesta.desde(pedido);
    }

    @Override
    @Transactional
    public PedidoDto.Respuesta calificar(Long id, PedidoDto.Calificacion datos) {
        Pedido pedido = buscar(id);
        if (pedido.getEstado() != Pedido.Estado.ENTREGADO) {
            throw new ConflictoException("Solo se puede calificar un pedido ENTREGADO");
        }
        pedido.setCalificacion(datos.calificacion());
        return PedidoDto.Respuesta.desde(pedido);
    }

    // Solo se puede eliminar mientras no esté pagado. El historial se borra en cascada.
    @Override
    @Transactional
    public void eliminar(Long id) {
        Pedido pedido = buscar(id);
        if (pedido.getEstado() != Pedido.Estado.PENDIENTE_PAGO) {
            throw new ConflictoException("Solo se puede eliminar un pedido en estado PENDIENTE_PAGO");
        }
        pedidoRepository.delete(pedido);
    }

    private Pedido buscar(Long id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido", id));
    }

    private Persona buscarPersona(Long id, String rol) {
        return personaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(rol, id));
    }

    private Sucursal buscarSucursal(Long id) {
        return sucursalRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Sucursal", id));
    }

    private Direccion buscarDireccion(Long id) {
        return direccionRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Dirección de destino", id));
    }

    private void validarPersonasDistintas(Long remitenteId, Long destinatarioId) {
        if (remitenteId.equals(destinatarioId)) {
            throw new SolicitudInvalidaException("El remitente y el destinatario deben ser personas distintas");
        }
    }

    private void registrarHistorial(Pedido pedido, String observacion) {
        historialRepository.save(new HistorialEstado(pedido, pedido.getEstado(), LocalDateTime.now(), observacion));
    }

    private Pedido.Estado siguienteEstado(Pedido.Estado actual) {
        Pedido.Estado[] estados = Pedido.Estado.values();
        int indice = actual.ordinal() + 1;
        if (indice >= estados.length) {
            throw new ConflictoException("El pedido ya está en estado final: " + actual);
        }
        return estados[indice];
    }

    private String generarCodigo() {
        return "ENC-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}
