package com.ecom.notificationservice.entite.evenements;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Journal des faits déjà consommés. L'identifiant du fait est la clé : un
 * second message portant le même {@code eventId} est un rejeu et ne doit pas
 * produire un second e-mail.
 */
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
