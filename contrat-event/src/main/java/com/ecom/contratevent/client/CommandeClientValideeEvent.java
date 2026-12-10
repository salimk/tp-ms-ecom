package com.ecom.contratevent.client;

import com.ecom.contratevent.commun.CommandePayload;
import com.ecom.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/**
 * Fait : le client de la commande est accepté.
 * Publié par {@code clients-service} (consommé par catalogue et commandes).
 */
public record CommandeClientValideeEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        CommandePayload commande
) implements EnvelopeEvenement {

    public static CommandeClientValideeEvent depuis(EnvelopeEvenement source,
                                                    CommandePayload commande) {
        return new CommandeClientValideeEvent(
                EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                source.correlationId(), source.eventId(), commande
        );
    }
}
