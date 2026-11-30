package com.encomiendas.pedidos.dto;

import com.encomiendas.pedidos.model.Persona;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * DTOs de personas (remitentes y destinatarios de pedidos).
 */
public class PersonaDto {

    private PersonaDto() {
    }

    /** Usado en POST y PUT: el PUT reemplaza todos los campos. */
    public record Guardar(
            @NotNull @Pattern(regexp = "[0-9]{7,8}", message = "debe tener 7 u 8 dígitos numéricos") String rut,
            @NotNull @Pattern(regexp = "[0-9K]", message = "debe ser un dígito o K mayúscula") String dv,
            @NotBlank @Size(max = 100) String primerNombre,
            @Size(max = 100) String segundoNombre,
            @NotBlank @Size(max = 100) String primerApellido,
            @NotBlank @Size(max = 100) String segundoApellido,
            @NotNull @Pattern(regexp = "9[0-9]{8}", message = "debe tener 9 dígitos y comenzar con 9") String celular,
            @NotNull @Email @Size(max = 150) String correo) {
    }

    public record Respuesta(
            Long id,
            String rut,
            String dv,
            String primerNombre,
            String segundoNombre,
            String primerApellido,
            String segundoApellido,
            String celular,
            String correo) {

        public static Respuesta desde(Persona p) {
            return new Respuesta(p.getId(), p.getRut(), p.getDv(), p.getPrimerNombre(), p.getSegundoNombre(),
                    p.getPrimerApellido(), p.getSegundoApellido(), p.getCelular(), p.getCorreo());
        }
    }
}
