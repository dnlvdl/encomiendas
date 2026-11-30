package com.encomiendas.autenticacion.config;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Agrega la cabecera X-Instancia con el nombre del contenedor que atendió la petición.
 * Con varias réplicas en Docker Swarm permite ver cómo se reparte la carga entre ellas.
 */
@Component
public class InstanciaFilter extends OncePerRequestFilter {

    private final String instancia = resolverNombre();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("X-Instancia", instancia);
        chain.doFilter(request, response);
    }

    // En Docker, HOSTNAME es el ID corto del contenedor.
    private static String resolverNombre() {
        String host = System.getenv("HOSTNAME");
        if (host != null && !host.isBlank()) {
            return host;
        }
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return "desconocido";
        }
    }
}
