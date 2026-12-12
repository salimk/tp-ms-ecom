package com.ecom.clientsservice.service;

import com.ecom.clientsservice.entite.Client;
import com.ecom.clientsservice.messaging.ClientEventPublisher;
import com.ecom.clientsservice.repository.ClientRepository;
import com.ecom.contratevent.client.CommandeClientRefuseeEvent;
import com.ecom.contratevent.client.CommandeClientValideeEvent;
import com.ecom.contratevent.commande.CommandeCreeeEvent;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Applique la règle de validation du client à une commande créée. Le
 * dédoublonnage, la décision et l'enregistrement du fait de sortie sont
 * validés dans la même transaction.
 */
@Slf4j
@Service
@AllArgsConstructor
public class ValidationClientService {

    /** Règle de validation : un client n'est accepté qu'en état 1. */
    private static final int ETAT_ACCEPTE = 1;

    private final ClientRepository clientRepository;
    private final ProcessedEventService processedEventService;
    private final ClientEventPublisher publisher;

    @Transactional
    public void traiterCommandeCreee(CommandeCreeeEvent event) {
        if (!processedEventService.marquerTraite(event.eventId())) {
            return;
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
