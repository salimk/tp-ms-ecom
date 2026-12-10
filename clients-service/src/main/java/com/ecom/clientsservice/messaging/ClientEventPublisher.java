package com.ecom.clientsservice.messaging;

import com.ecom.contratevent.client.CommandeClientRefuseeEvent;
import com.ecom.contratevent.client.CommandeClientValideeEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/** Publication des deux faits produits par clients-service. */
@Slf4j
@Component
public class ClientEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topicValidee;
    private final String topicRefusee;

    public ClientEventPublisher(
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.kafka.topic.commande-client-validee}") String topicValidee,
            @Value("${app.kafka.topic.commande-client-refusee}") String topicRefusee) {
        this.kafkaTemplate = kafkaTemplate;
        this.topicValidee = topicValidee;
        this.topicRefusee = topicRefusee;
    }

    public void publierValidee(CommandeClientValideeEvent event) {
        envoyer(topicValidee, event.commande().id(), event);
    }

    public void publierRefusee(CommandeClientRefuseeEvent event) {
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
