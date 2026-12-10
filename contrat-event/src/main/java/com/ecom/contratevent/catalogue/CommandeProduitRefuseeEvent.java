package com.ecom.contratevent.catalogue;

import com.ecom.contratevent.commun.CommandePayload;
import com.ecom.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/**
 * Fait : le stock ne permet pas de réserver, rien n'a été débité.
 * Publié par {@code catalogue-service} (consommé par commandes).
 */
public record CommandeProduitRefuseeEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        CommandePayload commande,
        String motif
) implements EnvelopeEvenement {

    public static CommandeProduitRefuseeEvent depuis(EnvelopeEvenement source,
                                                     CommandePayload commande,
                                                     String motif) {
        return new CommandeProduitRefuseeEvent(
                EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                source.correlationId(), source.eventId(), commande, motif
        );
    }
}
