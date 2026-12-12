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

import java.util.EnumSet;

/** Applique les transitions d'état ; un UPDATE sans effet signale un rejeu. */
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
    private final ProcessedEventService processedEventService;

    // Faits reçus

    @Transactional
    public void surClientValide(CommandeClientValideeEvent event) {
        if (!processedEventService.marquerTraite(event.eventId())) {
            return;
        }
        appliquer(event.commande().id(), event, event.commande(),
                "client.validee", StatutCommande.EN_ATTENTE_STOCK, ATTENTE_CLIENT, null);
    }

    @Transactional
    public void surClientRefuse(CommandeClientRefuseeEvent event) {
        if (!processedEventService.marquerTraite(event.eventId())) {
            return;
        }
        appliquer(event.commande().id(), event, event.commande(),
                "client.refusee", StatutCommande.ANNULEE, ATTENTE_CLIENT, event.motif());
    }

    @Transactional
    public void surProduitReserve(CommandeProduitReserveeEvent event) {
        if (!processedEventService.marquerTraite(event.eventId())) {
            return;
        }
        appliquer(event.commande().id(), event, event.commande(),
                "produit.reservee", StatutCommande.CONFIRMEE, AVANT_RESERVATION, null);
    }

    @Transactional
    public void surProduitRefuse(CommandeProduitRefuseeEvent event) {
        if (!processedEventService.marquerTraite(event.eventId())) {
            return;
        }
        appliquer(event.commande().id(), event, event.commande(),
                "produit.refusee", StatutCommande.ANNULEE, AVANT_RESERVATION, event.motif());
    }

    /** Annule après réservation, sans republier de fait. */
    @Transactional
    public void surAnnulationFinale(CommandeAnnuleeEvent event) {
        if (!processedEventService.marquerTraite(event.eventId())) {
            return;
        }
        Long commandeId = event.commande().id();
        int modifiees = commandeRepository.transitionner(
                commandeId, StatutCommande.ANNULEE, APRES_RESERVATION);

        log.info("[Saga] commande.annulee commandeId={} : {} ligne(s) modifiée(s)",
                commandeId, modifiees);
    }

    // Cœur commun

    /** Applique la transition, recopie les données enrichies puis publie le fait. */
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
            // Le motif reste en base pour GET /commandes/{id}.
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
            publisher.publier(annulee);
            return;
        }

        // Confirmation : fin de la saga.
        CommandePayload confirmeePayload = recuPayload.avecStatut(cible.name());
        CommandeConfirmeeEvent confirmee = CommandeConfirmeeEvent.depuis(recu, confirmeePayload);
        publisher.publier(confirmee);
    }
}
