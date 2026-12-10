package com.ecom.contratevent.client;

import com.ecom.contratevent.commun.CommandePayload;
import com.ecom.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/**
 * Fait : le client de la commande est refusé.
 * Publié par {@code clients-service} (consommé par commandes).
 */
public record CommandeClientRefuseeEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        CommandePayload commande,
        String motif
) implements EnvelopeEvenement {

    public static CommandeClientRefuseeEvent depuis(EnvelopeEvenement source,
                                                    CommandePayload commande,
                                                    String motif) {
        return new CommandeClientRefuseeEvent(
                EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                source.correlationId(), source.eventId(), commande, motif
        );
    }
}
