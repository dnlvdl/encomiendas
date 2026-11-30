"""Función Lambda «consulta» (detrás de API Gateway).

GET /notificaciones/{codigo} devuelve las notificaciones enviadas para una encomienda,
ordenadas de la más antigua a la más reciente.
"""
import json
import os
from decimal import Decimal

_tabla = None


def tabla():
    global _tabla
    if _tabla is None:
        import boto3
        _tabla = boto3.resource("dynamodb").Table(os.environ["TABLA_NOTIFICACIONES"])
    return _tabla


def _json(valor):
    # DynamoDB devuelve los números como Decimal.
    if isinstance(valor, Decimal):
        return int(valor) if valor == valor.to_integral_value() else float(valor)
    raise TypeError(f"No serializable: {type(valor)}")


def respuesta(status: int, cuerpo) -> dict:
    return {
        "statusCode": status,
        "headers": {"Content-Type": "application/json; charset=utf-8"},
        "body": json.dumps(cuerpo, ensure_ascii=False, default=_json),
    }


def handler(event, context):
    codigo = (event.get("pathParameters") or {}).get("codigo", "").strip()
    if not codigo:
        return respuesta(400, {"status": 400, "mensaje": "Debe indicar el código de seguimiento"})

    from boto3.dynamodb.conditions import Key
    resultado = tabla().query(
        KeyConditionExpression=Key("codigoSeguimiento").eq(codigo),
        ScanIndexForward=True,
    )
    items = resultado.get("Items", [])
    if not items:
        return respuesta(404, {"status": 404, "mensaje": f"No hay notificaciones para {codigo}"})

    notificaciones = [
        {
            "estado": i["estadoNuevo"],
            "estadoAnterior": i.get("estadoAnterior"),
            "mensaje": i["mensaje"],
            "canal": i.get("canal"),
            "fecha": i["fechaEvento"].split("#")[0],
        }
        for i in items
    ]
    return respuesta(200, {
        "codigoSeguimiento": codigo,
        "pedidoId": items[0].get("pedidoId"),
        "total": len(notificaciones),
        "notificaciones": notificaciones,
    })
