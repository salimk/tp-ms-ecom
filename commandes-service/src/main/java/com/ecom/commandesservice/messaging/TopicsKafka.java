package com.ecom.commandesservice.messaging;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Les sept topics de la saga, injectés depuis la configuration. Le
 * constructeur est explicite : les {@code @Value} portent sur ses paramètres,
 * et non sur des champs.
 */
@Getter
@Component
public class TopicsKafka {

    private final String commandeCree;
    private final String commandeClientValidee;
    private final String commandeClientRefusee;
    private final String commandeProduitReservee;
    private final String commandeProduitRefusee;
    private final String commandeConfirmee;
    private final String commandeAnnulee;

    public TopicsKafka(
            @Value("${app.kafka.topic.commande-cree}") String commandeCree,
            @Value("${app.kafka.topic.commande-client-validee}") String commandeClientValidee,
            @Value("${app.kafka.topic.commande-client-refusee}") String commandeClientRefusee,
            @Value("${app.kafka.topic.commande-produit-reservee}") String commandeProduitReservee,
            @Value("${app.kafka.topic.commande-produit-refusee}") String commandeProduitRefusee,
            @Value("${app.kafka.topic.commande-confirmee}") String commandeConfirmee,
            @Value("${app.kafka.topic.commande-annulee}") String commandeAnnulee) {
        this.commandeCree = commandeCree;
        this.commandeClientValidee = commandeClientValidee;
        this.commandeClientRefusee = commandeClientRefusee;
        this.commandeProduitReservee = commandeProduitReservee;
        this.commandeProduitRefusee = commandeProduitRefusee;
        this.commandeConfirmee = commandeConfirmee;
        this.commandeAnnulee = commandeAnnulee;
    }
}
