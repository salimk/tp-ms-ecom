package com.ecom.catalogueservice.service;

import com.ecom.catalogueservice.entite.evenements.ProcessedEvent;
import com.ecom.catalogueservice.repository.evenements.ProcessedEventRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/** Dédoublonnage des faits reçus ; la marque est écrite dans la transaction de l'effet. */
@Slf4j
@Service
@AllArgsConstructor
public class ProcessedEventService {

    private final ProcessedEventRepository repository;

    /** @return false si le fait a déjà été traité. */
    public boolean marquerTraite(UUID eventId) {
        if (repository.existsByEventId(eventId)) {
            log.info("[Kafka] Fait déjà traité : eventId={} : rejeu ignoré", eventId);
            return false;
        }
        repository.save(new ProcessedEvent(eventId, Instant.now()));
        return true;
    }
}
