package com.ecom.commandesservice.service;

import com.ecom.commandesservice.enums.StatutCommande;
import com.ecom.commandesservice.messaging.CommandeEventPublisher;
import com.ecom.commandesservice.repository.CommandeRepository;
import com.ecom.contratevent.client.CommandeClientRefuseeEvent;
import com.ecom.contratevent.client.CommandeClientValideeEvent;
import com.ecom.contratevent.catalogue.CommandeProduitRefuseeEvent;
import com.ecom.contratevent.catalogue.CommandeProduitReserveeEvent;
import com.ecom.contratevent.commande.CommandeAnnuleeEvent;
import com.ecom.contratevent.commande.CommandeConfirmeeEvent;
import com.ecom.contratevent.commun.CommandePayload;
import com.ecom.contratevent.commun.EnvelopeEvenement;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.EnumSet;

/**
 * Application des transitions d'état déclenchées par les faits reçus. Chaque
 * transition est un UPDATE conditionnel : aucune ligne modifiée ({@code 0})
 * signifie un rejeu ou un message trop tardif, cas journalisé sans erreur ni
 * publication.
 */
@Slf4j
@Service
@AllArgsConstructor
public class CommandeTransitionService {

    private static final EnumSet<StatutCommande> ATTENTE_CLIENT =
            EnumSet.of(StatutCommande.EN_ATTENTE_CLIENT);
    private static final EnumSet<StatutCommande> AVANT_RESERVATION =
            EnumSet.of(StatutCommande.EN_ATTENTE_CLIENT, StatutCommande.EN_ATTENTE_STOCK);
    private static final EnumSet<StatutCommande> APRES_RESERVATION =
            EnumSet.of(StatutCommande.EN_ATTENTE_STOCK, StatutCommande.CONFIRMEE);

    private final CommandeRepository commandeRepository;
    private final CommandeEventPublisher publisher;

    // Faits reçus

    @Transactional
    public void surClientValide(CommandeClientValideeEvent event) {
        appliquer(event.commande().id(), event, event.commande(),
                "client.validee", StatutCommande.EN_ATTENTE_STOCK, ATTENTE_CLIENT, null);
    }

    @Transactional
    public void surClientRefuse(CommandeClientRefuseeEvent event) {
        appliquer(event.commande().id(), event, event.commande(),
                "client.refusee", StatutCommande.ANNULEE, ATTENTE_CLIENT, event.motif());
    }

    @Transactional
    public void surProduitReserve(CommandeProduitReserveeEvent event) {
        appliquer(event.commande().id(), event, event.commande(),
                "produit.reservee", StatutCommande.CONFIRMEE, AVANT_RESERVATION, null);
    }

    @Transactional
    public void surProduitRefuse(CommandeProduitRefuseeEvent event) {
        appliquer(event.commande().id(), event, event.commande(),
                "produit.refusee", StatutCommande.ANNULEE, AVANT_RESERVATION, event.motif());
    }

    /**
     * Annulation décidée après la réservation : la commande repasse en
     * {@code ANNULEE}. Aucun fait n'est republié, sinon la transition
     * s'auto-alimenterait ; le stock est rendu par catalogue-service.
     */
    @Transactional
    public void surAnnulationFinale(CommandeAnnuleeEvent event) {
        Long commandeId = event.commande().id();
        int modifiees = commandeRepository.transitionner(
                commandeId, StatutCommande.ANNULEE, APRES_RESERVATION);

        log.info("[Saga] commande.annulee commandeId={} : {} ligne(s) modifiée(s)",
                commandeId, modifiees);
    }

    // Cœur commun

    /**
     * Applique la transition, recopie les données enrichies (e-mail, prix)
     * puis publie le fait de sortie.
     *
     * @param motif {@code null} pour une confirmation, texte pour une annulation
     */
    private void appliquer(Long commandeId, EnvelopeEvenement recu, CommandePayload recuPayload,
                           String fait, StatutCommande cible,
                           EnumSet<StatutCommande> attendus, String motif) {
        int modifiees = commandeRepository.transitionner(commandeId, cible, attendus);

        if (modifiees == 0) {
            // Rejeu ou message tardif : rien à publier.
            log.info("[Saga] {}({}) commandeId={} ignoré : déjà traitée ou statut incompatible",
                    fait, cible, commandeId);
            return;
        }

        log.info("[Saga] {}({}) commandeId={} appliqué", fait, cible, commandeId);

        // Recopie du payload enrichi dans l'entité, après l'UPDATE de statut.
        commandeRepository.findById(commandeId).ifPresent(commande -> {
            if (recuPayload.emailClient() != null) {
                commande.setEmailClient(recuPayload.emailClient());
            }
            // Le motif reste en base : c'est la seule trace lisible par le client
            // via GET /commandes/{id} une fois la commande annulée.
            if (motif != null) {
                commande.setMotifAnnulation(motif);
            }
            if (recuPayload.prixTotal() != null
                    && recuPayload.prixTotal().signum() > 0) {
                commande.setPrixTotal(recuPayload.prixTotal());
            }
            for (CommandePayload.LigneCommandePayload lignePayload : recuPayload.lignesCommande()) {
                commande.getLignesCommande().stream()
                        .filter(l -> l.getProduitId().equals(lignePayload.produitId()))
                        .findFirst()
                        .ifPresent(ligne -> {
                            if (lignePayload.prixUnitaire() != null
                                    && lignePayload.prixUnitaire().signum() > 0) {
                                ligne.setPrixUnitaire(lignePayload.prixUnitaire());
                                ligne.setSousTotal(lignePayload.sousTotal());
                            }
                        });
            }
        });

        if (cible == StatutCommande.ANNULEE) {
            CommandeAnnuleeEvent annulee = CommandeAnnuleeEvent.depuis(recu, recuPayload, motif);
            publierApresCommit(() -> publisher.publier(annulee));
            return;
        }

        // Confirmation : seule transition qui termine la saga par un succès.
        CommandePayload confirmeePayload = recuPayload.avecStatut(cible.name());
        CommandeConfirmeeEvent confirmee = CommandeConfirmeeEvent.depuis(recu, confirmeePayload);
        publierApresCommit(() -> publisher.publier(confirmee));
    }

    private void publierApresCommit(Runnable action) {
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
                });
    }
}
