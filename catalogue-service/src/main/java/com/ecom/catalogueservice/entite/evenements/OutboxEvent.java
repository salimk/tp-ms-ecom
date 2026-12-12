package com.ecom.catalogueservice.entite.evenements;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/** Fait écrit dans la transaction métier puis envoyé à Kafka. */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "outbox_event")
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant du fait, utilisé aussi pour le dédoublonnage. */
    @Column(nullable = false, unique = true)
    private UUID eventId;

    /** Clé de partition Kafka : garde l'ordre des faits d'une commande. */
    @Column(nullable = false, length = 255)
    private String clePartition;

    @Column(nullable = false, length = 255)
    private String topic;

    /** JSON du fait, sérialisé une seule fois. */
    @Lob
    @Column(nullable = false)
    private String payload;

    /** 0 = en attente, 1 = envoyé. */
    @Column(nullable = false)
    private int statut;

    @Column(nullable = false)
    private Instant creeLe;

    private Instant envoyeLe;
}
