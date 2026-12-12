package com.ecom.notificationservice.entite.evenements;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/** Faits déjà consommés ; l'eventId sert de clé de dédoublonnage. */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "processed_event")
public class ProcessedEvent {

    @Id
    @Column(nullable = false)
    private UUID eventId;

    @Column(nullable = false)
    private Instant traiteLe;
}
