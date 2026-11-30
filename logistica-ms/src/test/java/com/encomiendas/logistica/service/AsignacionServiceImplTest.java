package com.encomiendas.logistica.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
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

import com.encomiendas.logistica.dto.AsignacionDto;
import com.encomiendas.logistica.exception.ConflictoException;
import com.encomiendas.logistica.exception.SolicitudInvalidaException;
import com.encomiendas.logistica.model.Asignacion;
import com.encomiendas.logistica.model.Ruta;
import com.encomiendas.logistica.model.Vehiculo;
import com.encomiendas.logistica.repository.AsignacionRepository;
import com.encomiendas.logistica.repository.RutaRepository;
import com.encomiendas.logistica.repository.VehiculoRepository;
import com.encomiendas.logistica.service.impl.AsignacionServiceImpl;

@ExtendWith(MockitoExtension.class)
class AsignacionServiceImplTest {

    @Mock
    private AsignacionRepository asignacionRepository;
    @Mock
    private VehiculoRepository vehiculoRepository;
    @Mock
    private RutaRepository rutaRepository;

    private AsignacionServiceImpl service;
    private Vehiculo vehiculo;
    private Ruta ruta;

    @BeforeEach
    void preparar() {
        service = new AsignacionServiceImpl(asignacionRepository, vehiculoRepository, rutaRepository);
        vehiculo = new Vehiculo("ABCD12", new BigDecimal("500"));
        ruta = new Ruta("Centro - Providencia", 1L);
    }

    private void vehiculoYRutaExisten() {
        when(asignacionRepository.findByPedidoIdAndEstado(1L, Asignacion.Estado.ACTIVA)).thenReturn(Optional.empty());
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo));
        when(rutaRepository.findById(1L)).thenReturn(Optional.of(ruta));
    }

    @Test
    void crearAsignacionValidaQuedaActiva() {
        vehiculoYRutaExisten();
        when(asignacionRepository.existsByVehiculoIdAndEstado(any(), eq(Asignacion.Estado.ACTIVA))).thenReturn(false);
        when(asignacionRepository.save(any(Asignacion.class))).thenAnswer(inv -> inv.getArgument(0));

        AsignacionDto.Respuesta respuesta = service.crear(
                new AsignacionDto.Crear(1L, 1L, 1L, 7L, new BigDecimal("100")));

        assertThat(respuesta.estado()).isEqualTo(Asignacion.Estado.ACTIVA);
        assertThat(respuesta.conductorId()).isEqualTo(7L);
    }

    @Test
    void pesoMayorALaCapacidadDevuelveError() {
        vehiculoYRutaExisten();
        when(asignacionRepository.existsByVehiculoIdAndEstado(any(), eq(Asignacion.Estado.ACTIVA))).thenReturn(false);

        assertThatThrownBy(() -> service.crear(new AsignacionDto.Crear(1L, 1L, 1L, 7L, new BigDecimal("900"))))
                .isInstanceOf(SolicitudInvalidaException.class);
        verify(asignacionRepository, never()).save(any());
    }

    @Test
    void vehiculoEnMantencionDevuelveConflicto() {
        vehiculo.setEstado(Vehiculo.Estado.EN_MANTENCION);
        vehiculoYRutaExisten();

        assertThatThrownBy(() -> service.crear(new AsignacionDto.Crear(1L, 1L, 1L, 7L, new BigDecimal("10"))))
                .isInstanceOf(ConflictoException.class);
    }

    @Test
    void noSePuedeEliminarUnaAsignacionActiva() {
        Asignacion activa = new Asignacion(1L, vehiculo, ruta, 7L);
        when(asignacionRepository.findById(anyLong())).thenReturn(Optional.of(activa));

        assertThatThrownBy(() -> service.eliminar(5L)).isInstanceOf(ConflictoException.class);
        verify(asignacionRepository, never()).delete(any());
    }

    @Test
    void cancelarAsignacionActiva() {
        Asignacion activa = new Asignacion(1L, vehiculo, ruta, 7L);
        when(asignacionRepository.findById(5L)).thenReturn(Optional.of(activa));

        AsignacionDto.Respuesta respuesta = service.cambiarEstado(5L,
                new AsignacionDto.CambioEstado(Asignacion.Estado.CANCELADA));

        assertThat(respuesta.estado()).isEqualTo(Asignacion.Estado.CANCELADA);
    }
}
