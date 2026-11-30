package com.encomiendas.autenticacion.dto;

import java.util.List;

import com.encomiendas.autenticacion.model.Permiso;
import com.encomiendas.autenticacion.model.Rol;

public class RolDto {

    private RolDto() {
    }

    public record Respuesta(Long id, String nombre, List<String> permisos) {

        public static Respuesta desde(Rol r) {
            List<String> permisos = r.getPermisos().stream().map(Permiso::getCodigo).sorted().toList();
            return new Respuesta(r.getId(), r.getNombre(), permisos);
        }
    }
}
