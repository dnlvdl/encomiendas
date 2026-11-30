package com.encomiendas.autenticacion.service;

import com.encomiendas.autenticacion.dto.AuthDto;

public interface AuthService {

    /** Valida usuario y clave; si son correctos registra el último acceso. */
    AuthDto.Respuesta login(AuthDto.Login datos);
}
