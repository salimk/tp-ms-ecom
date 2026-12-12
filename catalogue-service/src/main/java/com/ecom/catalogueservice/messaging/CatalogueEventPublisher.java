package com.ecom.catalogueservice.messaging;

import com.ecom.catalogueservice.service.OutboxService;
import com.ecom.contratevent.catalogue.CommandeProduitRefuseeEvent;
import com.ecom.contratevent.catalogue.CommandeProduitReserveeEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Publication des deux faits produits par catalogue-service. */
@Component
public class CatalogueEventPublisher {

    private final OutboxService outbox;
    private final String topicReservee;
    private final String topicRefusee;

    public CatalogueEventPublisher(
            OutboxService outbox,
            @Value("${app.kafka.topic.commande-produit-reservee}") String topicReservee,
            @Value("${app.kafka.topic.commande-produit-refusee}") String topicRefusee) {
        this.outbox = outbox;
        this.topicReservee = topicReservee;
        this.topicRefusee = topicRefusee;
    }

    public void publierReservee(CommandeProduitReserveeEvent event) {
        outbox.emettre(topicReservee, String.valueOf(event.commande().id()), event);
    }

    public void publierRefusee(CommandeProduitRefuseeEvent event) {
        outbox.emettre(topicRefusee, String.valueOf(event.commande().id()), event);
    }
}
