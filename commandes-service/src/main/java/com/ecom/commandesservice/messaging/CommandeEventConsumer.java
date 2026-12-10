package com.ecom.commandesservice.messaging;

import com.ecom.commandesservice.service.CommandeTransitionService;
import com.ecom.contratevent.client.CommandeClientRefuseeEvent;
import com.ecom.contratevent.client.CommandeClientValideeEvent;
import com.ecom.contratevent.catalogue.CommandeProduitRefuseeEvent;
import com.ecom.contratevent.catalogue.CommandeProduitReserveeEvent;
import com.ecom.contratevent.commande.CommandeAnnuleeEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Consommateur des faits auxquels commandes-service réagit. La charge arrive
 * en JSON brut ({@code StringDeserializer}) : le type est choisi selon le
 * topic dans chaque listener.
 */
@Slf4j
@Component
@AllArgsConstructor
public class CommandeEventConsumer {

    private final ObjectMapper objectMapper;
    private final CommandeTransitionService transitions;

    @KafkaListener(topics = "${app.kafka.topic.commande-client-validee}")
    public void surClientValide(@Payload String charge) {
        CommandeClientValideeEvent event = lire(charge, CommandeClientValideeEvent.class,
                "commande.client.validee");
        transitions.surClientValide(event);
    }

    @KafkaListener(topics = "${app.kafka.topic.commande-client-refusee}")
    public void surClientRefuse(@Payload String charge) {
        CommandeClientRefuseeEvent event = lire(charge, CommandeClientRefuseeEvent.class,
                "commande.client.refusee");
        transitions.surClientRefuse(event);
    }

    @KafkaListener(topics = "${app.kafka.topic.commande-produit-reservee}")
    public void surProduitReserve(@Payload String charge) {
        CommandeProduitReserveeEvent event = lire(charge, CommandeProduitReserveeEvent.class,
                "commande.produit.reservee");
        transitions.surProduitReserve(event);
    }

    @KafkaListener(topics = "${app.kafka.topic.commande-annulee}")
    public void surAnnulation(@Payload String charge) {
        CommandeAnnuleeEvent event = lire(charge, CommandeAnnuleeEvent.class,
                "commande.annulee");
        transitions.surAnnulationFinale(event);
    }

    @KafkaListener(topics = "${app.kafka.topic.commande-produit-refusee}")
    public void surProduitRefuse(@Payload String charge) {
        CommandeProduitRefuseeEvent event = lire(charge, CommandeProduitRefuseeEvent.class,
                "commande.produit.refusee");
        transitions.surProduitRefuse(event);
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
