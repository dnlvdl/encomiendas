package com.encomiendas.pedidos.evento;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.MessageAttributeValue;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageResponse;

/**
 * Productor de la cola: envía cada evento como mensaje a Amazon SQS.
 * Las credenciales las toma del rol IAM del nodo EC2 (no hay claves en el código ni en la imagen).
 */
public class PublicadorSqs implements PublicadorEventos {

    private static final Logger log = LoggerFactory.getLogger(PublicadorSqs.class);

    private final SqsClient sqs;
    private final String urlCola;

    public PublicadorSqs(SqsClient sqs, String urlCola) {
        this.sqs = sqs;
        this.urlCola = urlCola;
    }

    @Override
    public void publicar(PedidoEvento evento) {
        SendMessageResponse respuesta = sqs.sendMessage(SendMessageRequest.builder()
                .queueUrl(urlCola)
                .messageBody(evento.aJson())
                .messageAttributes(java.util.Map.of(
                        "tipo", MessageAttributeValue.builder()
                                .dataType("String").stringValue(evento.tipo().name()).build()))
                .build());
        log.info("Evento {} del pedido {} enviado a SQS (mensaje {})",
                evento.tipo(), evento.codigoSeguimiento(), respuesta.messageId());
    }
}
