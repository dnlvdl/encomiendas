package com.encomiendas.autenticacion.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.encomiendas.autenticacion.dto.AuthDto;
import com.encomiendas.autenticacion.exception.CredencialesInvalidasException;
import com.encomiendas.autenticacion.model.Usuario;
import com.encomiendas.autenticacion.repository.UsuarioRepository;
import com.encomiendas.autenticacion.service.impl.AuthServiceImpl;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private AuthServiceImpl service;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        service = new AuthServiceImpl(usuarioRepository, encoder);
        usuario = new Usuario("admin.logistica", encoder.encode("clave123"), 3L, Set.of());
    }

    @Test
    void loginCorrectoRegistraUltimoAcceso() {
        when(usuarioRepository.findByUsername("admin.logistica")).thenReturn(Optional.of(usuario));

        AuthDto.Respuesta respuesta = service.login(new AuthDto.Login("admin.logistica", "clave123"));

        assertThat(respuesta.username()).isEqualTo("admin.logistica");
        assertThat(usuario.getUltimoAcceso()).isNotNull();
    }

    @Test
    void claveIncorrectaDevuelve401() {
        when(usuarioRepository.findByUsername("admin.logistica")).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> service.login(new AuthDto.Login("admin.logistica", "claveMala")))
                .isInstanceOf(CredencialesInvalidasException.class);
    }

    @Test
    void usuarioInactivoNoPuedeEntrar() {
        usuario.setActivo(false);
        when(usuarioRepository.findByUsername("admin.logistica")).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> service.login(new AuthDto.Login("admin.logistica", "clave123")))
                .isInstanceOf(CredencialesInvalidasException.class);
    }

    @Test
    void usuarioInexistenteDevuelve401() {
        when(usuarioRepository.findByUsername("nadie")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new AuthDto.Login("nadie", "x")))
                .isInstanceOf(CredencialesInvalidasException.class);
    }
}
