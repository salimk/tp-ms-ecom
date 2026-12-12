package com.ecom.commandesservice.service;

import com.ecom.commandesservice.entite.evenements.OutboxEvent;
import com.ecom.commandesservice.repository.evenements.OutboxEventRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/** Republie périodiquement les faits que le broker n'a pas acquittés. */
@Slf4j
@Component
public class OutboxRelay {

    private final OutboxEventRepository repository;
    private final OutboxService outboxService;
    private final long minAgeMs;

    public OutboxRelay(OutboxEventRepository repository,
                       OutboxService outboxService,
                       @Value("${app.outbox.min-age-ms:30000}") long minAgeMs) {
        this.repository = repository;
        this.outboxService = outboxService;
        this.minAgeMs = minAgeMs;
    }

    @Scheduled(fixedDelayString = "${app.outbox.retry-interval-ms:30000}")
    public void reprendreEnAttente() {
        Instant limite = Instant.now().minusMillis(minAgeMs);
        List<OutboxEvent> lignes =
                repository.findByStatutAndCreeLeBefore(OutboxService.EN_ATTENTE, limite);

        if (lignes.isEmpty()) {
            return;
        }

        log.info("[Kafka] Reprise de {} fait(s) sans acquittement", lignes.size());
        for (OutboxEvent ligne : lignes) {
            outboxService.envoyer(ligne.getTopic(), ligne.getClePartition(),
                    ligne.getPayload(), ligne.getEventId());
        }
    }
}
