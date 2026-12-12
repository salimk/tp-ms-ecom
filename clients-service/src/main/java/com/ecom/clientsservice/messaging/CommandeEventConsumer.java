package com.ecom.clientsservice.messaging;

import com.ecom.clientsservice.service.ValidationClientService;
import com.ecom.contratevent.commande.CommandeCreeeEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Réagit à {@code commande.cree} : délègue l'application de SA règle de
 * validation sur le client, qui publie {@code client.validee} ou
 * {@code client.refusee}.
 */
@Slf4j
@Component
@AllArgsConstructor
public class CommandeEventConsumer {

    private final ObjectMapper objectMapper;
    private final ValidationClientService validationService;

    @KafkaListener(topics = "${app.kafka.topic.commande-cree}")
    public void surCommandeCreee(@Payload String charge) {
        CommandeCreeeEvent event;
        try {
            event = objectMapper.readValue(charge, CommandeCreeeEvent.class);
        } catch (Exception ex) {
            log.error("[Kafka] Message illisible sur commande.cree : {}",
                    ex.getMessage());
            throw new IllegalArgumentException("Événement commande.cree illisible", ex);
        }

        validationService.traiterCommandeCreee(event);
    }
}
