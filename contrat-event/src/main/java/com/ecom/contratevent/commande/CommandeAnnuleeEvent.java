package com.ecom.contratevent.commande;

import com.ecom.contratevent.commun.CommandePayload;
import com.ecom.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/**
 * Fait : la commande est annulée (client ou stock refusé).
 * Publié par {@code commandes-service}.
 */
public record CommandeAnnuleeEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        CommandePayload commande,
        String motif
) implements EnvelopeEvenement {

    public static CommandeAnnuleeEvent depuis(EnvelopeEvenement source,
                                              CommandePayload commande,
                                              String motif) {
        return new CommandeAnnuleeEvent(
                EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                source.correlationId(), source.eventId(), commande, motif
        );
    }
}
