package com.encomiendas.autenticacion.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.encomiendas.autenticacion.model.Rol;
import com.encomiendas.autenticacion.model.Usuario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UsuarioDto {

    private UsuarioDto() {
    }

    public record Crear(
            @NotBlank @Size(max = 50) String username,
            @NotBlank @Size(min = 6, max = 100) String password,
            @NotNull Long trabajadorId,
            @NotEmpty List<String> rolesNombres) {
    }

    /** PUT: si {@code password} viene null se mantiene la clave actual. */
    public record Actualizar(
            @NotBlank @Size(max = 50) String username,
            @Size(min = 6, max = 100) String password,
            @NotNull Long trabajadorId,
            @NotEmpty List<String> rolesNombres) {
    }

    /** La clave (ni su hash) nunca se devuelve. */
    public record Respuesta(
            Long id,
            String username,
            Long trabajadorId,
            boolean activo,
            List<String> roles,
            LocalDateTime creadoEn,
            LocalDateTime ultimoAcceso) {

        public static Respuesta desde(Usuario u) {
            List<String> roles = u.getRoles().stream().map(Rol::getNombre).sorted().toList();
            return new Respuesta(u.getId(), u.getUsername(), u.getTrabajadorId(), u.isActivo(),
                    roles, u.getCreadoEn(), u.getUltimoAcceso());
        }
    }
}
