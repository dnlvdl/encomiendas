package com.encomiendas.pedidos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import com.encomiendas.pedidos.dto.PedidoDto;
import com.encomiendas.pedidos.evento.PedidoEvento;
import com.encomiendas.pedidos.exception.ConflictoException;
import com.encomiendas.pedidos.exception.RecursoNoEncontradoException;
import com.encomiendas.pedidos.exception.SolicitudInvalidaException;
import com.encomiendas.pedidos.model.Comuna;
import com.encomiendas.pedidos.model.Direccion;
import com.encomiendas.pedidos.model.HistorialEstado;
import com.encomiendas.pedidos.model.Pedido;
import com.encomiendas.pedidos.model.Persona;
import com.encomiendas.pedidos.model.Region;
import com.encomiendas.pedidos.model.Sucursal;
import com.encomiendas.pedidos.repository.DireccionRepository;
import com.encomiendas.pedidos.repository.HistorialEstadoRepository;
import com.encomiendas.pedidos.repository.PedidoRepository;
import com.encomiendas.pedidos.repository.PersonaRepository;
import com.encomiendas.pedidos.repository.SucursalRepository;
import com.encomiendas.pedidos.service.impl.PedidoServiceImpl;

/**
 * Pruebas unitarias del service: los repositorios se simulan con Mockito,
 * así que no necesitan SQL Server y corren en el pipeline de CI.
 */
@ExtendWith(MockitoExtension.class)
class PedidoServiceImplTest {

    @Mock
    private PedidoRepository pedidoRepository;
    @Mock
    private PersonaRepository personaRepository;
    @Mock
    private SucursalRepository sucursalRepository;
    @Mock
    private DireccionRepository direccionRepository;
    @Mock
    private HistorialEstadoRepository historialRepository;
    @Mock
    private ApplicationEventPublisher eventos;

    private PedidoServiceImpl service;

    private Persona remitente;
    private Persona destinatario;
    private Sucursal sucursal;
    private Direccion direccion;

    @BeforeEach
    void preparar() {
        service = new PedidoServiceImpl(pedidoRepository, personaRepository, sucursalRepository,
                direccionRepository, historialRepository, eventos);
        remitente = new Persona("12345678", "5", "Ana", null, "Pérez", "Soto", "912345678", "ana@test.cl");
        destinatario = new Persona("98765432", "1", "Luis", null, "Gómez", "Rojas", "987654321", "luis@test.cl");
        Comuna comuna = new Comuna(new Region("Metropolitana"), "Santiago");
        direccion = new Direccion(comuna, "Santiago", "Calle Destino", "55", null);
        sucursal = new Sucursal("Sucursal Centro", direccion);
    }

    private PedidoDto.Crear datosValidos() {
        return new PedidoDto.Crear(1L, 2L, 1L, 2L, Pedido.Tamano.MEDIANO, new BigDecimal("2.50"),
                true, false, false, true);
    }

    private Pedido pedidoEn(Pedido.Estado estado) {
        Pedido pedido = new Pedido("ENC-TEST", remitente, destinatario, sucursal, direccion,
                Pedido.Tamano.PEQUENO, new BigDecimal("1.00"), false, false, false, true);
        pedido.setEstado(estado);
        return pedido;
    }

    @Test
    void crearPedidoQuedaPendienteDePagoYRegistraHistorial() {
        when(personaRepository.findById(1L)).thenReturn(Optional.of(remitente));
        when(personaRepository.findById(2L)).thenReturn(Optional.of(destinatario));
        when(sucursalRepository.findById(1L)).thenReturn(Optional.of(sucursal));
        when(direccionRepository.findById(2L)).thenReturn(Optional.of(direccion));

        PedidoDto.Respuesta respuesta = service.crear(datosValidos());

        assertThat(respuesta.estado()).isEqualTo(Pedido.Estado.PENDIENTE_PAGO);
        assertThat(respuesta.codigoSeguimiento()).startsWith("ENC-");
        verify(pedidoRepository).save(any(Pedido.class));
        verify(historialRepository).save(any(HistorialEstado.class));
        verify(eventos).publishEvent(any(PedidoEvento.class));
    }

    @Test
    void crearConRemitenteIgualAlDestinatarioDevuelveError() {
        PedidoDto.Crear datos = new PedidoDto.Crear(1L, 1L, 1L, 2L, Pedido.Tamano.MEDIANO,
                new BigDecimal("2.50"), false, false, false, true);

        assertThatThrownBy(() -> service.crear(datos)).isInstanceOf(SolicitudInvalidaException.class);
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    void crearConRemitenteInexistenteDevuelve404() {
        when(personaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.crear(datosValidos())).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void cambiarEstadoSoloPermiteElSiguiente() {
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedidoEn(Pedido.Estado.PENDIENTE_PAGO)));

        PedidoDto.Respuesta respuesta = service.cambiarEstado(1L,
                new PedidoDto.CambioEstado(Pedido.Estado.PAGADO, "Pago recibido"));

        assertThat(respuesta.estado()).isEqualTo(Pedido.Estado.PAGADO);
        verify(eventos).publishEvent(any(PedidoEvento.class));
    }

    @Test
    void cambiarEstadoSaltandoPasosDevuelveConflicto() {
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedidoEn(Pedido.Estado.PENDIENTE_PAGO)));

        assertThatThrownBy(() -> service.cambiarEstado(1L,
                new PedidoDto.CambioEstado(Pedido.Estado.ENTREGADO, null)))
                .isInstanceOf(ConflictoException.class);
        verify(eventos, never()).publishEvent(any(Object.class));
    }

    @Test
    void eliminarPedidoPagadoDevuelveConflicto() {
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedidoEn(Pedido.Estado.PAGADO)));

        assertThatThrownBy(() -> service.eliminar(1L)).isInstanceOf(ConflictoException.class);
        verify(pedidoRepository, never()).delete(any());
    }

    @Test
    void calificarPedidoNoEntregadoDevuelveConflicto() {
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedidoEn(Pedido.Estado.EN_TRANSITO)));

        assertThatThrownBy(() -> service.calificar(1L, new PedidoDto.Calificacion(5)))
                .isInstanceOf(ConflictoException.class);
    }
}
