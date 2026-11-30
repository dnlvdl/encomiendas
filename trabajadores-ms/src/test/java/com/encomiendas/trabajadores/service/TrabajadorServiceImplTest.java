package com.encomiendas.trabajadores.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.encomiendas.trabajadores.dto.TrabajadorDto;
import com.encomiendas.trabajadores.exception.ConflictoException;
import com.encomiendas.trabajadores.exception.SolicitudInvalidaException;
import com.encomiendas.trabajadores.model.Trabajador;
import com.encomiendas.trabajadores.repository.TrabajadorRepository;
import com.encomiendas.trabajadores.service.impl.TrabajadorServiceImpl;

@ExtendWith(MockitoExtension.class)
class TrabajadorServiceImplTest {

    private static final Long CARGO_CONDUCTOR = 1L;
    private static final Long CARGO_ADMINISTRATIVO = 2L;

    @Mock
    private TrabajadorRepository trabajadorRepository;

    private TrabajadorServiceImpl service;

    @BeforeEach
    void preparar() {
        service = new TrabajadorServiceImpl(trabajadorRepository, CARGO_CONDUCTOR);
    }

    private TrabajadorDto.Guardar datos(Long cargoId, String licencia) {
        return new TrabajadorDto.Guardar("12345678", "5", "Pedro", null, "Pérez", "González",
                "912345678", "pedro@correo.cl", cargoId, LocalDate.of(2024, 3, 1), licencia);
    }

    @Test
    void conductorSinLicenciaDevuelveError() {
        when(trabajadorRepository.findByRut("12345678")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.crear(datos(CARGO_CONDUCTOR, " ")))
                .isInstanceOf(SolicitudInvalidaException.class);
        verify(trabajadorRepository, never()).save(any());
    }

    @Test
    void administrativoQuedaSinLicenciaAunqueLaEnvie() {
        when(trabajadorRepository.findByRut("12345678")).thenReturn(Optional.empty());
        when(trabajadorRepository.save(any(Trabajador.class))).thenAnswer(inv -> inv.getArgument(0));

        TrabajadorDto.Respuesta respuesta = service.crear(datos(CARGO_ADMINISTRATIVO, "LIC-123"));

        assertThat(respuesta.licencia()).isNull();
        assertThat(respuesta.activo()).isTrue();
    }

    @Test
    void rutDuplicadoDevuelveConflicto() {
        Trabajador existente = new Trabajador("12345678", "5", "Otro", null, "A", "B", "912345678",
                "otro@correo.cl", CARGO_ADMINISTRATIVO, LocalDate.of(2023, 1, 1), null);
        when(trabajadorRepository.findByRut("12345678")).thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> service.crear(datos(CARGO_ADMINISTRATIVO, null)))
                .isInstanceOf(ConflictoException.class);
    }
}
