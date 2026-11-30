"""Pruebas unitarias de las funciones Lambda. DynamoDB se reemplaza por una tabla falsa en memoria.
Ejecutar desde la raíz:  python -m pytest serverless/pruebas -v
"""
import json
import sys
from pathlib import Path

import pytest

RAIZ = Path(__file__).resolve().parents[1]


def cargar(modulo):
    import importlib.util
    spec = importlib.util.spec_from_file_location(modulo, RAIZ / modulo / "app.py")
    m = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(m)
    return m


class TablaFalsa:
    def __init__(self, items=None, fallar_con=None):
        self.items = list(items or [])
        self.fallar_con = fallar_con

    def put_item(self, Item):
        if self.fallar_con and Item["codigoSeguimiento"] == self.fallar_con:
            raise RuntimeError("error simulado de DynamoDB")
        self.items.append(Item)


def mensaje_sqs(id_mensaje, **evento):
    base = {"tipo": "PEDIDO_ESTADO_CAMBIADO", "pedidoId": 7, "codigoSeguimiento": "ENC-ABC123",
            "estadoAnterior": "PENDIENTE_PAGO", "estadoNuevo": "PAGADO", "fecha": "2026-11-30T12:00:00"}
    base.update(evento)
    return {"messageId": id_mensaje, "body": json.dumps(base)}


# ------------------------------------------------------------------ notificador
def test_notificador_guarda_una_notificacion_por_mensaje():
    notificador = cargar("notificador")
    falsa = TablaFalsa()
    notificador._tabla = falsa

    resultado = notificador.handler({"Records": [mensaje_sqs("m1"), mensaje_sqs("m2", estadoNuevo="ASIGNADO")]}, None)

    assert resultado == {"batchItemFailures": []}
    assert [i["estadoNuevo"] for i in falsa.items] == ["PAGADO", "ASIGNADO"]
    assert "ENC-ABC123" in falsa.items[0]["mensaje"]
    assert falsa.items[0]["fechaEvento"] == "2026-11-30T12:00:00#m1"


def test_notificador_devuelve_solo_los_mensajes_fallidos():
    notificador = cargar("notificador")
    notificador._tabla = TablaFalsa(fallar_con="ENC-FALLA")
    lote = {"Records": [
        mensaje_sqs("ok"),
        mensaje_sqs("mal-dynamo", codigoSeguimiento="ENC-FALLA"),
        {"messageId": "mal-json", "body": "esto no es json"},
        mensaje_sqs("mal-estado", estadoNuevo="PERDIDO"),
    ]}

    resultado = notificador.handler(lote, None)

    assert [f["itemIdentifier"] for f in resultado["batchItemFailures"]] == ["mal-dynamo", "mal-json", "mal-estado"]


def test_notificacion_de_pedido_creado_no_tiene_estado_anterior():
    notificador = cargar("notificador")
    item = notificador.construir_notificacion(
        {"tipo": "PEDIDO_CREADO", "pedidoId": 1, "codigoSeguimiento": "ENC-1", "estadoNuevo": "PENDIENTE_PAGO"}, "x")
    assert item["estadoAnterior"] == "-"
    assert item["tipo"] == "PEDIDO_CREADO"


# ------------------------------------------------------------------ consulta
class TablaConsulta:
    def __init__(self, items):
        self.items = items

    def query(self, **_):
        return {"Items": self.items}


def test_consulta_devuelve_las_notificaciones():
    consulta = cargar("consulta")
    pytest.importorskip("boto3")
    from decimal import Decimal
    consulta._tabla = TablaConsulta([
        {"codigoSeguimiento": "ENC-1", "fechaEvento": "2026-11-30T12:00:00#a", "pedidoId": Decimal(3),
         "estadoNuevo": "PENDIENTE_PAGO", "estadoAnterior": "-", "mensaje": "registrada", "canal": "EMAIL_SIMULADO"},
        {"codigoSeguimiento": "ENC-1", "fechaEvento": "2026-11-30T12:05:00#b", "pedidoId": Decimal(3),
         "estadoNuevo": "PAGADO", "estadoAnterior": "PENDIENTE_PAGO", "mensaje": "pagada", "canal": "EMAIL_SIMULADO"},
    ])

    r = consulta.handler({"pathParameters": {"codigo": "ENC-1"}}, None)
    cuerpo = json.loads(r["body"])

    assert r["statusCode"] == 200
    assert cuerpo["total"] == 2 and cuerpo["pedidoId"] == 3
    assert cuerpo["notificaciones"][1]["fecha"] == "2026-11-30T12:05:00"


def test_consulta_sin_codigo_devuelve_400():
    consulta = cargar("consulta")
    r = consulta.handler({"pathParameters": None}, None)
    assert r["statusCode"] == 400


def test_consulta_sin_resultados_devuelve_404():
    consulta = cargar("consulta")
    pytest.importorskip("boto3")
    consulta._tabla = TablaConsulta([])
    r = consulta.handler({"pathParameters": {"codigo": "NOEXISTE"}}, None)
    assert r["statusCode"] == 404
