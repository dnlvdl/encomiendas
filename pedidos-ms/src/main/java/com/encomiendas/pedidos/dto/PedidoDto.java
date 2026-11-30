package com.encomiendas.pedidos.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.encomiendas.pedidos.model.HistorialEstado;
import com.encomiendas.pedidos.model.Pedido;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * DTOs de entrada y salida de pedidos. Las entidades JPA nunca salen del service.
 */
public class PedidoDto {

    private PedidoDto() {
    }

    /** POST /api/v1/pedidos */
    public record Crear(
            @NotNull Long remitenteId,
            @NotNull Long destinatarioId,
            @NotNull Long sucursalId,
            @NotNull Long destinoDireccionId,
            @NotNull Pedido.Tamano tamano,
            @NotNull @DecimalMin("0.01") @DecimalMax(value = "50.00", message = "no puede superar 50 kg") BigDecimal pesoKg,
            boolean esFragil,
            boolean esRigido,
            boolean esDelicado,
            @AssertTrue(message = "debe aceptar la declaración") boolean declaracionAceptada) {
    }

    /** PUT /api/v1/pedidos/{id}: reemplaza los datos editables (solo en PENDIENTE_PAGO). */
    public record Actualizar(
            @NotNull Long remitenteId,
            @NotNull Long destinatarioId,
            @NotNull Long sucursalId,
            @NotNull Long destinoDireccionId,
            @NotNull Pedido.Tamano tamano,
            @NotNull @DecimalMin("0.01") @DecimalMax(value = "50.00", message = "no puede superar 50 kg") BigDecimal pesoKg,
            boolean esFragil,
            boolean esRigido,
            boolean esDelicado) {
    }

    /** PATCH /api/v1/pedidos/{id}/estado */
    public record CambioEstado(
            @NotNull Pedido.Estado estado,
            @Size(max = 200) String observacion) {
    }

    /** PATCH /api/v1/pedidos/{id}/calificacion */
    public record Calificacion(
            @NotNull @Min(1) @Max(5) Integer calificacion) {
    }

    public record Respuesta(
            Long id,
            String codigoSeguimiento,
            Pedido.Estado estado,
            Long remitenteId,
            Long destinatarioId,
            Long sucursalId,
            Long destinoDireccionId,
            Pedido.Tamano tamano,
            BigDecimal pesoKg,
            boolean esFragil,
            boolean esRigido,
            boolean esDelicado,
            Integer calificacion,
            LocalDateTime creadoEn) {

        public static Respuesta desde(Pedido p) {
            return new Respuesta(
                    p.getId(),
                    p.getCodigoSeguimiento(),
                    p.getEstado(),
                    p.getRemitente().getId(),
                    p.getDestinatario().getId(),
                    p.getSucursal().getId(),
                    p.getDestinoDireccion().getId(),
                    p.getTamano(),
                    p.getPesoKg(),
                    p.isEsFragil(),
                    p.isEsRigido(),
                    p.isEsDelicado(),
                    p.getCalificacion(),
                    p.getCreadoEn());
        }
    }

    public record HistorialRespuesta(
            Long id,
            Pedido.Estado estado,
            LocalDateTime fecha,
            String observacion) {

        public static HistorialRespuesta desde(HistorialEstado h) {
            return new HistorialRespuesta(h.getId(), h.getEstado(), h.getFecha(), h.getObservacion());
        }
    }
}
