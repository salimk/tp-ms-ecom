package com.ecom.catalogueservice.service;

import com.ecom.catalogueservice.entite.evenements.OutboxEvent;
import com.ecom.catalogueservice.repository.evenements.OutboxEventRepository;
import com.ecom.contratevent.commun.EnvelopeEvenement;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.UUID;

/** Écrit le fait en base dans la transaction métier, puis l'envoie après le commit. */
@Slf4j
@Service
@AllArgsConstructor
public class OutboxService {

    static final int EN_ATTENTE = 0;
    static final int ENVOYE = 1;

    private final ObjectMapper objectMapper;
    private final OutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final TransactionTemplate transactionTemplate;

    /** Persiste le fait et programme son envoi après le commit. */
    public void emettre(String topic, String cle, EnvelopeEvenement evenement) {
        String payload = serialiser(evenement);

        OutboxEvent ligne = new OutboxEvent();
        ligne.setEventId(evenement.eventId());
        ligne.setTopic(topic);
        ligne.setClePartition(cle);
        ligne.setPayload(payload);
        ligne.setStatut(EN_ATTENTE);
        ligne.setCreeLe(Instant.now());
        repository.save(ligne);

        apresCommit(() -> envoyer(topic, cle, payload, evenement.eventId()));
    }

    /** Envoie une ligne persistée ; l'acquittement ouvre sa propre transaction. */
    void envoyer(String topic, String cle, String payload, UUID eventId) {
        kafkaTemplate.send(topic, cle, payload)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("[Kafka] Échec de publication sur {} : eventId={} : {}",
                                topic, eventId, ex.getMessage());
                        return;
                    }
                    marquerEnvoye(eventId);
                    log.info("[Kafka] Publié sur {} : partition={} offset={} eventId={}",
                            topic, result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset(), eventId);
                });
    }

    /** Passe la ligne à « envoyé ». */
    void marquerEnvoye(UUID eventId) {
        transactionTemplate.executeWithoutResult(status ->
                repository.marquerEnvoye(eventId, ENVOYE, Instant.now()));
    }

    /** Sérialise une seule fois : la même chaîne est stockée puis envoyée. */
    private String serialiser(EnvelopeEvenement evenement) {
        try {
            return objectMapper.writeValueAsString(evenement);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Événement non sérialisable : eventId=" + evenement.eventId(), ex);
        }
    }

    /** Exécute une action après le commit. */
    private void apresCommit(Runnable action) {
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        try {
                            action.run();
                        } catch (RuntimeException ex) {
                            log.error("[Kafka] Envoi après commit impossible, la ligne sera reprise : {}",
                                    ex.getMessage());
                        }
                    }
                });
    }
}
