package com.ecom.commandesservice.entite.evenements;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Fait produit par le service, écrit dans la même transaction que le
 * changement d'état puis envoyé à Kafka. La ligne reste en statut
 * {@code 0} tant que le broker ne l'a pas acquittée ; elle est alors
 * republiée par le relais.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "outbox_event")
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant de l'occurrence : clé d'envoi et de dédoublonnage chez les consommateurs. */
    @Column(nullable = false, unique = true)
    private UUID eventId;

    /** Clé de partition Kafka : tous les faits d'une commande restent ordonnés. */
    @Column(nullable = false, length = 255)
    private String clePartition;

    @Column(nullable = false, length = 255)
    private String topic;

    /** JSON du fait, sérialisé une seule fois. */
    @Lob
    @Column(nullable = false)
    private String payload;

    /** {@code 0} = en attente d'acquittement, {@code 1} = envoyé. */
    @Column(nullable = false)
    private int statut;

    @Column(nullable = false)
    private Instant creeLe;

    private Instant envoyeLe;
}
