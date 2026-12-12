package com.ecom.clientsservice.messaging;

import com.ecom.clientsservice.service.OutboxService;
import com.ecom.contratevent.client.CommandeClientRefuseeEvent;
import com.ecom.contratevent.client.CommandeClientValideeEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Publication des deux faits produits par clients-service. */
@Component
public class ClientEventPublisher {

    private final OutboxService outbox;
    private final String topicValidee;
    private final String topicRefusee;

    public ClientEventPublisher(
            OutboxService outbox,
            @Value("${app.kafka.topic.commande-client-validee}") String topicValidee,
            @Value("${app.kafka.topic.commande-client-refusee}") String topicRefusee) {
        this.outbox = outbox;
        this.topicValidee = topicValidee;
        this.topicRefusee = topicRefusee;
    }

    public void publierValidee(CommandeClientValideeEvent event) {
        outbox.emettre(topicValidee, String.valueOf(event.commande().id()), event);
    }

    public void publierRefusee(CommandeClientRefuseeEvent event) {
        outbox.emettre(topicRefusee, String.valueOf(event.commande().id()), event);
    }
}
