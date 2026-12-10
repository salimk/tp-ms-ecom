package com.ecom.contratevent.commun;

import java.time.Instant;
import java.util.UUID;

/**
 * Enveloppe commune aux sept événements de la saga. Elle ne transporte que
 * des métadonnées de traçabilité ; la charge métier est portée par
 * {@link CommandePayload}.
 */
public interface EnvelopeEvenement {

    /** Identifiant de cette occurrence : sert à détecter un rejeu. */
    UUID eventId();

    /** Version du contrat. Initialement 1. */
    int eventVersion();

    /** Horodatage UTC de création, format ISO-8601. */
    String occurredAt();

    /** Le processus : l'idempotencyKey de la commande. */
    String correlationId();

    /** eventId du message déclencheur, null au premier événement. */
    UUID causationId();

    /** Horodatage courant, au format ISO-8601 UTC. */
    static String maintenant() {
        return Instant.now().toString();
    }

    /** Nouvel identifiant d'occurrence. */
    static UUID occurrence() {
        return UUID.randomUUID();
    }
}
