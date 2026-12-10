package com.ecom.contratevent.commande;

import com.ecom.contratevent.commun.CommandePayload;
import com.ecom.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/**
 * Fait : la commande a été enregistrée. Publié par {@code commandes-service}.
 */
public record CommandeCreeeEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        CommandePayload commande
) implements EnvelopeEvenement {

    public static CommandeCreeeEvent creer(CommandePayload commande, String correlationId) {
        return new CommandeCreeeEvent(
                EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                correlationId, null, commande
        );
    }
}
