package com.ecom.commandesservice.messaging;

import com.ecom.commandesservice.service.OutboxService;
import com.ecom.contratevent.commande.CommandeAnnuleeEvent;
import com.ecom.contratevent.commande.CommandeConfirmeeEvent;
import com.ecom.contratevent.commande.CommandeCreeeEvent;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Publication des trois faits produits par commandes-service.
 * La clé Kafka est {@code commandeId} : tous les événements d'une commande
 * vont dans la même partition, donc dans l'ordre.
 */
@Component
@AllArgsConstructor
public class CommandeEventPublisher {

    private final OutboxService outbox;
    private final TopicsKafka topics;

    public void publier(CommandeCreeeEvent event) {
        outbox.emettre(topics.getCommandeCree(),
                String.valueOf(event.commande().id()), event);
    }

    public void publier(CommandeConfirmeeEvent event) {
        outbox.emettre(topics.getCommandeConfirmee(),
                String.valueOf(event.commande().id()), event);
    }

    public void publier(CommandeAnnuleeEvent event) {
        outbox.emettre(topics.getCommandeAnnulee(),
                String.valueOf(event.commande().id()), event);
    }
}
