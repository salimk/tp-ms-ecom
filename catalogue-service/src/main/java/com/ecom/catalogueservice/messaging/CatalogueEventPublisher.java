package com.ecom.catalogueservice.messaging;

import com.ecom.contratevent.catalogue.CommandeProduitRefuseeEvent;
import com.ecom.contratevent.catalogue.CommandeProduitReserveeEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/** Publication des deux faits produits par catalogue-service. */
@Slf4j
@Component
public class CatalogueEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topicReservee;
    private final String topicRefusee;

    public CatalogueEventPublisher(
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.kafka.topic.commande-produit-reservee}") String topicReservee,
            @Value("${app.kafka.topic.commande-produit-refusee}") String topicRefusee) {
        this.kafkaTemplate = kafkaTemplate;
        this.topicReservee = topicReservee;
        this.topicRefusee = topicRefusee;
    }

    public void publierReservee(CommandeProduitReserveeEvent event) {
        envoyer(topicReservee, event.commande().id(), event);
    }

    public void publierRefusee(CommandeProduitRefuseeEvent event) {
        envoyer(topicRefusee, event.commande().id(), event);
    }

    private void envoyer(String topic, Long commandeId, Object event) {
        kafkaTemplate.send(topic, String.valueOf(commandeId), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("[Kafka] Échec de publication sur {} : commandeId={} : {}",
                                topic, commandeId, ex.getMessage());
                    } else {
                        log.info("[Kafka] Publié sur {} : commandeId={} partition={} offset={}",
                                topic, commandeId,
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}
