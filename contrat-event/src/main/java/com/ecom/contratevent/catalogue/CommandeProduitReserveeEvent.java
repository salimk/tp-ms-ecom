package com.ecom.contratevent.catalogue;

import com.ecom.contratevent.commun.CommandePayload;
import com.ecom.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/**
 * Fait : le stock de tous les produits est réservé.
 * Publié par {@code catalogue-service} (consommé par commandes).
 */
public record CommandeProduitReserveeEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        CommandePayload commande,
        Long reservationId
) implements EnvelopeEvenement {

    public static CommandeProduitReserveeEvent depuis(EnvelopeEvenement source,
                                                      CommandePayload commande,
                                                      Long reservationId) {
        return new CommandeProduitReserveeEvent(
                EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                source.correlationId(), source.eventId(), commande, reservationId
        );
    }
}
