package com.ecom.catalogueservice.messaging;

import com.ecom.catalogueservice.service.ReservationService;
import com.ecom.contratevent.client.CommandeClientValideeEvent;
import com.ecom.contratevent.commande.CommandeAnnuleeEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Réagit à {@code commande.client.validee} : tente la réservation du stock et
 * publie le fait correspondant (accepté ou refusé). Réagit aussi à
 * {@code commande.annulee} : libère la réservation acquise, pour que le stock
 * soit rendu quand une annulation suit la réservation.
 */
@Slf4j
@Component
@AllArgsConstructor
public class CommandeEventConsumer {

    private final ObjectMapper objectMapper;
    private final ReservationService reservationService;

    @KafkaListener(topics = "${app.kafka.topic.commande-client-validee}")
    public void surClientValide(@Payload String charge) {
        CommandeClientValideeEvent event = lire(charge, CommandeClientValideeEvent.class,
                "commande.client.validee");
        reservationService.traiterValidation(event);
    }

    @KafkaListener(topics = "${app.kafka.topic.commande-annulee}")
    public void surCommandeAnnulee(@Payload String charge) {
        CommandeAnnuleeEvent event = lire(charge, CommandeAnnuleeEvent.class,
                "commande.annulee");
        reservationService.traiterAnnulation(event);
    }

    private <T> T lire(String charge, Class<T> type, String topic) {
        try {
            return objectMapper.readValue(charge, type);
        } catch (Exception ex) {
            log.error("[Kafka] Message illisible sur {} : {}", topic, ex.getMessage());
            throw new IllegalArgumentException("Événement illisible sur " + topic, ex);
        }
    }
}
