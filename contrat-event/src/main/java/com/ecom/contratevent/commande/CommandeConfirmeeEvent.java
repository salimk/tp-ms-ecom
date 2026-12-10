package com.ecom.contratevent.commande;

import com.ecom.contratevent.commun.CommandePayload;
import com.ecom.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/**
 * Fait : le stock est réservé, la commande est confirmée.
 * Publié par {@code commandes-service} (consommé par notification).
 */
public record CommandeConfirmeeEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        CommandePayload commande
) implements EnvelopeEvenement {

    public static CommandeConfirmeeEvent depuis(EnvelopeEvenement source,
                                                CommandePayload commande) {
        return new CommandeConfirmeeEvent(
                EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                source.correlationId(), source.eventId(), commande
        );
    }
}
