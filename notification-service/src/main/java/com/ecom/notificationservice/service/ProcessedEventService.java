package com.ecom.notificationservice.service;

import com.ecom.notificationservice.entite.evenements.ProcessedEvent;
import com.ecom.notificationservice.repository.evenements.ProcessedEventRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/**
 * Dédoublonnage des faits reçus. La vérification et l'enregistrement se font
 * dans la transaction du traitement appelant : si l'envoi échoue, la marque
 * est annulée et le message pourra être rejoué.
 */
@Slf4j
@Service
@AllArgsConstructor
public class ProcessedEventService {

    private final ProcessedEventRepository repository;

    /**
     * Enregistre le fait dans la transaction courante.
     *
     * @return {@code false} si le fait a déjà été traité, auquel cas l'appelant
     *         doit s'arrêter sans erreur (le message est acquitté normalement)
     */
    public boolean marquerTraite(UUID eventId) {
        if (repository.existsByEventId(eventId)) {
            log.info("[Kafka] Fait déjà traité : eventId={} : rejeu ignoré", eventId);
            return false;
        }
        repository.save(new ProcessedEvent(eventId, Instant.now()));
        return true;
    }
}
