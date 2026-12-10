package com.ecom.clientsservice.messaging;

import com.ecom.clientsservice.entite.Client;
import com.ecom.clientsservice.repository.ClientRepository;
import com.ecom.contratevent.client.CommandeClientRefuseeEvent;
import com.ecom.contratevent.client.CommandeClientValideeEvent;
import com.ecom.contratevent.commande.CommandeCreeeEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Réagit à {@code commande.cree} : applique SA règle de validation sur le
 * client, puis publie {@code client.validee} ou {@code client.refusee}.
 */
@Slf4j
@Component
@AllArgsConstructor
public class CommandeEventConsumer {

    /** Règle de validation : un client n'est accepté qu'en état 1. */
    private static final int ETAT_ACCEPTE = 1;

    private final ObjectMapper objectMapper;
    private final ClientRepository clientRepository;
    private final ClientEventPublisher publisher;

    @KafkaListener(topics = "${app.kafka.topic.commande-cree}")
    public void surCommandeCreee(@Payload String charge) {
        CommandeCreeeEvent event;
        try {
            event = objectMapper.readValue(charge, CommandeCreeeEvent.class);
        } catch (Exception ex) {
            log.error("[Kafka] Message illisible sur commande.cree : {}",
                    ex.getMessage());
            throw new IllegalArgumentException("Événement commande.cree illisible", ex);
        }

        Long clientId = event.commande().clientId();
        Optional<Client> client = clientRepository.findById(clientId);

        if (client.isPresent() && client.get().getEtat() == ETAT_ACCEPTE) {
            // L'e-mail du client est figé dans le payload.
            var enrichi = event.commande().avecEmailClient(client.get().getEmail());
            publisher.publierValidee(
                    CommandeClientValideeEvent.depuis(event, enrichi));
            log.info("[Saga] client.validee publié : commandeId={} clientId={} email={} ",
                    event.commande().id(), clientId, client.get().getEmail());
        } else {
            String motif = client.isEmpty()
                    ? "client inconnu"
                    : "client en état " + client.get().getEtat();
            publisher.publierRefusee(
                    CommandeClientRefuseeEvent.depuis(event, event.commande(), motif));
            log.info("[Saga] client.refusee publié : commandeId={} clientId={} motif={}",
                    event.commande().id(), clientId, motif);
        }
    }
}
