package com.encomiendas.pedidos.evento;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

/**
 * Elige el publicador según el entorno: si existe SQS_URL (en AWS) usa la cola; si no, solo registra en el log.
 */
@Configuration
public class EventosConfig {

    private static final Logger log = LoggerFactory.getLogger(EventosConfig.class);

    @Bean
    public PublicadorEventos publicadorEventos(
            @Value("${encomiendas.eventos.sqs-url:}") String urlCola,
            @Value("${encomiendas.eventos.region:us-east-1}") String region) {
        if (urlCola == null || urlCola.isBlank()) {
            log.info("Eventos de pedidos: sin cola configurada, se registran en el log");
            return new PublicadorLog();
        }
        log.info("Eventos de pedidos: se publican en SQS {}", urlCola);
        SqsClient sqs = SqsClient.builder().region(Region.of(region)).build();
        return new PublicadorSqs(sqs, urlCola);
    }
}
