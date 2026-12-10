package com.ecom.commandesservice.service;

import com.ecom.commandesservice.dto.CommandeDtoFull;
import com.ecom.commandesservice.dto.LigneCommandeDtoFull;
import com.ecom.commandesservice.entite.Commande;
import com.ecom.commandesservice.entite.LigneCommande;
import com.ecom.commandesservice.enums.StatutCommande;
import com.ecom.commandesservice.exception.RessourceIntrouvableException;
import com.ecom.commandesservice.feignClient.ClientDto;
import com.ecom.commandesservice.feignClient.ProduitDto;
import com.ecom.commandesservice.feignClient.ResilientRequests;
import com.ecom.commandesservice.mapper.CommandeEventMapper;
import com.ecom.commandesservice.mapper.CommandeMapperDetailFull;
import com.ecom.commandesservice.messaging.CommandeEventPublisher;
import com.ecom.commandesservice.repository.CommandeRepository;
import com.ecom.contratevent.commande.CommandeCreeeEvent;
import com.ecom.contratevent.commun.CommandePayload;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Date;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@AllArgsConstructor
public class CommandeService {

    private final CommandeRepository commandeRepository;
    private final ResilientRequests resilientRequests;
    private final CommandeMapperDetailFull commandeMapperDetailFull;
    private final CommandeEventMapper eventMapper;
    private final CommandeEventPublisher eventPublisher;

    public List<Commande> listallCommande() {
        return commandeRepository.findAll();
    }

    public Commande getCommandeById(Long id) {
        return commandeRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Commande introuvable"));
    }

    @RateLimiter(name = "consultation", fallbackMethod = "ConsultationLimitee")
    @Transactional(readOnly = true)
    public CommandeDtoFull getCommandeFullById(Long id) {
        Commande commande = commandeRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Commande introuvable"));
        CommandeDtoFull commandeDtoFull = commandeMapperDetailFull.toDto(commande);

        ClientDto client = resilientRequests.getClientByIdFb(commande.getClientId());
        commandeDtoFull.setClientEmail(client.getEmail());
        commandeDtoFull.setClientName(client.getName());
        for (LigneCommandeDtoFull ligne : commandeDtoFull.getLignesCommande()) {
            ProduitDto produit = resilientRequests.getProduitByIdFb(ligne.getProduitId());
            ligne.setProduitsku(produit.getSku());
            ligne.setProduitNom(produit.getNom());
            ligne.setProduitDescription(produit.getDescription());
        }
        return commandeDtoFull;
    }

    public CommandeDtoFull ConsultationLimitee(Long id, RequestNotPermitted cause) {
        Commande commande = this.getCommandeById(id);
        return commandeMapperDetailFull.toDto(commande);
    }

    /** Enregistre la commande puis publie {@code commande.cree} après le commit. */
    @Transactional
    public Commande createCommande(Commande commande, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()
                || idempotencyKey.length() > 255) {
            throw new IllegalArgumentException("Clé d’idempotence invalide");
        }

        Optional<Commande> commandeExistante =
                commandeRepository.findCommandeByIdempotencyKey(idempotencyKey);
        if (commandeExistante.isPresent()) {
            throw new IllegalArgumentException("Opération déjà traitée");
        }
        commande.setIdempotencyKey(idempotencyKey);
        commande.setDateCommande(new Date());
        commande.setStatut(StatutCommande.EN_ATTENTE_CLIENT);

        for (LigneCommande ligne : commande.getLignesCommande()) {
            ligne.setCommande(commande);
        }

        Commande enregistree = commandeRepository.save(commande);

        // L'événement est construit ici : plus aucune lecture d'entité après le commit.
        CommandePayload payload = eventMapper.toPayload(enregistree);

        CommandeCreeeEvent evenement = CommandeCreeeEvent.creer(payload, idempotencyKey);
        afterCommit(() -> eventPublisher.publier(evenement));

        return enregistree;
    }

    /** Exécute une action une fois la transaction validée. */
    private void afterCommit(Runnable action) {
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        try {
                            action.run();
                        } catch (RuntimeException ex) {
                            log.error("[Kafka] Publication après commit impossible : {}", ex.getMessage());
                        }
                    }
                }
        );
    }
}
