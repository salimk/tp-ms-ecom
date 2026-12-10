package com.ecom.catalogueservice.messaging;

import com.ecom.catalogueservice.service.ReservationService;
import com.ecom.contratevent.catalogue.CommandeProduitRefuseeEvent;
import com.ecom.contratevent.catalogue.CommandeProduitReserveeEvent;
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
    private final CatalogueEventPublisher publisher;

    @KafkaListener(topics = "${app.kafka.topic.commande-client-validee}")
    public void surClientValide(@Payload String charge) {
        CommandeClientValideeEvent event;
        try {
            event = objectMapper.readValue(charge, CommandeClientValideeEvent.class);
        } catch (Exception ex) {
            log.error("[Kafka] Message illisible sur commande.client.validee : {}",
                    ex.getMessage());
            throw new IllegalArgumentException("Événement commande.client.validee illisible", ex);
        }

        // Le catalogue fige les prix dans le payload avant republication.
        var enrichi = reservationService.enrichirAvecPrix(event.commande());

        ReservationService.Resultat resultat = reservationService.reserver(event.commande());

        if (resultat.reservee()) {
            publisher.publierReservee(CommandeProduitReserveeEvent.depuis(
                    event, enrichi, resultat.reservationId()));
            log.info("[Saga] produit.reservee publié : commandeId={} reservationId={} prixTotal={}",
                    event.commande().id(), resultat.reservationId(), enrichi.prixTotal());
        } else {
            publisher.publierRefusee(CommandeProduitRefuseeEvent.depuis(
                    event, enrichi, resultat.motif()));
            log.info("[Saga] produit.refusee publié : commandeId={} motif={}",
                    event.commande().id(), resultat.motif());
        }
    }

    @KafkaListener(topics = "${app.kafka.topic.commande-annulee}")
    public void surCommandeAnnulee(@Payload String charge) {
        CommandeAnnuleeEvent event;
        try {
            event = objectMapper.readValue(charge, CommandeAnnuleeEvent.class);
        } catch (Exception ex) {
            log.error("[Kafka] Message illisible sur commande.annulee : {}",
                    ex.getMessage());
            throw new IllegalArgumentException("Événement commande.annulee illisible", ex);
        }

        reservationService.liberer(event.commande());
    }
}
