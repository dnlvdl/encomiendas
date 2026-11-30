"""Función Lambda «notificador» (consumidor de la cola SQS).

pedidos-ms publica un evento en la cola cada vez que se crea un pedido o cambia su estado.
Esta función lee esos mensajes en lotes, arma la notificación para el cliente y la guarda
en la tabla DynamoDB de notificaciones (simula el envío de un correo).

Si un mensaje falla, solo ese mensaje vuelve a la cola (ReportBatchItemFailures);
después de 3 intentos pasa a la cola de mensajes fallidos (DLQ).
"""
import json
import logging
import os
from datetime import datetime, timezone

logger = logging.getLogger()
logger.setLevel(logging.INFO)

MENSAJES = {
    "PENDIENTE_PAGO": "Tu encomienda {codigo} fue registrada. Queda pendiente el pago.",
    "PAGADO": "Recibimos el pago de tu encomienda {codigo}. Pronto la asignaremos a un vehículo.",
    "ASIGNADO": "Tu encomienda {codigo} fue asignada a un vehículo y a un conductor.",
    "EN_TRANSITO": "Tu encomienda {codigo} va en camino a su destino.",
    "ENTREGADO": "Tu encomienda {codigo} fue entregada. ¡Gracias por preferirnos!",
}

_tabla = None


def tabla():
    """Crea el cliente de DynamoDB una sola vez por contenedor de Lambda (se reutiliza entre invocaciones)."""
    global _tabla
    if _tabla is None:
        import boto3
        _tabla = boto3.resource("dynamodb").Table(os.environ["TABLA_NOTIFICACIONES"])
    return _tabla


def construir_notificacion(evento: dict, id_mensaje: str) -> dict:
    """Transforma el evento de pedidos-ms en el registro de notificación que se guarda."""
    codigo = evento["codigoSeguimiento"]
    estado = evento["estadoNuevo"]
    if estado not in MENSAJES:
        raise ValueError(f"Estado desconocido: {estado}")
    fecha = evento.get("fecha") or datetime.now(timezone.utc).isoformat()
    return {
        "codigoSeguimiento": codigo,
        # Clave de orden: fecha del evento + id del mensaje (evita choques si llegan dos en el mismo instante).
        "fechaEvento": f"{fecha}#{id_mensaje}",
        "pedidoId": int(evento["pedidoId"]),
        "tipo": evento.get("tipo", "PEDIDO_ESTADO_CAMBIADO"),
        "estadoAnterior": evento.get("estadoAnterior") or "-",
        "estadoNuevo": estado,
        "mensaje": MENSAJES[estado].format(codigo=codigo),
        "canal": "EMAIL_SIMULADO",
        "procesadoEn": datetime.now(timezone.utc).isoformat(),
    }


def handler(event, context):
    fallidos = []
    registros = event.get("Records", [])
    for registro in registros:
        id_mensaje = registro.get("messageId", "sin-id")
        try:
            evento = json.loads(registro["body"])
            notificacion = construir_notificacion(evento, id_mensaje)
            tabla().put_item(Item=notificacion)
            logger.info(json.dumps({
                "accion": "notificacion_guardada",
                "codigo": notificacion["codigoSeguimiento"],
                "estado": notificacion["estadoNuevo"],
                "mensajeSqs": id_mensaje,
            }, ensure_ascii=False))
        except Exception:
            logger.exception("No se pudo procesar el mensaje %s", id_mensaje)
            fallidos.append({"itemIdentifier": id_mensaje})

    logger.info("Lote procesado: %d mensajes, %d con error", len(registros), len(fallidos))
    return {"batchItemFailures": fallidos}
