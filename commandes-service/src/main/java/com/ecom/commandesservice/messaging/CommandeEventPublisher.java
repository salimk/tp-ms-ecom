package com.ecom.commandesservice.messaging;

import com.ecom.contratevent.commande.CommandeAnnuleeEvent;
import com.ecom.contratevent.commande.CommandeConfirmeeEvent;
import com.ecom.contratevent.commande.CommandeCreeeEvent;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Publication des trois faits produits par commandes-service.
 * La clé Kafka est {@code commandeId} : tous les événements d'une commande
 * vont dans la même partition, donc dans l'ordre.
 */
@Slf4j
@Component
@AllArgsConstructor
public class CommandeEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final TopicsKafka topics;

    public void publier(CommandeCreeeEvent event) {
        envoyer(topics.getCommandeCree(), event.commande().id(), event, event.eventId());
    }

    public void publier(CommandeConfirmeeEvent event) {
        envoyer(topics.getCommandeConfirmee(), event.commande().id(), event, event.eventId());
    }

    public void publier(CommandeAnnuleeEvent event) {
        envoyer(topics.getCommandeAnnulee(), event.commande().id(), event, event.eventId());
    }

    private void envoyer(String topic, Long commandeId, Object event, UUID eventId) {
        kafkaTemplate.send(topic, String.valueOf(commandeId), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("[Kafka] Échec de publication sur {} : commandeId={} eventId={} : {}",
                                topic, commandeId, eventId, ex.getMessage());
                    } else {
                        log.info("[Kafka] Publié sur {} : commandeId={} partition={} offset={} eventId={}",
                                topic, commandeId,
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset(),
                                eventId);
                    }
                });
    }
}
