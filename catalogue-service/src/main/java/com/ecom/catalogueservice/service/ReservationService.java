package com.ecom.catalogueservice.service;

import com.ecom.catalogueservice.entite.Produit;
import com.ecom.catalogueservice.entite.Reservation;
import com.ecom.catalogueservice.entite.StatutReservation;
import com.ecom.catalogueservice.messaging.CatalogueEventPublisher;
import com.ecom.catalogueservice.repository.ProduitRepository;
import com.ecom.catalogueservice.repository.ReservationRepository;
import com.ecom.contratevent.catalogue.CommandeProduitRefuseeEvent;
import com.ecom.contratevent.catalogue.CommandeProduitReserveeEvent;
import com.ecom.contratevent.client.CommandeClientValideeEvent;
import com.ecom.contratevent.commande.CommandeAnnuleeEvent;
import com.ecom.contratevent.commun.CommandePayload;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Réservation du stock, dédoublonnage et écriture du fait dans une même transaction. */
@Slf4j
@Service
@AllArgsConstructor
public class ReservationService {

    /** Réservation acquise (avec son id) ou refusée (avec son motif). */
    public record Resultat(boolean reservee, Long reservationId, String motif) {}

    private final ProduitRepository produitRepository;
    private final ReservationRepository reservationRepository;
    private final ProcessedEventService processedEventService;
    private final CatalogueEventPublisher publisher;

    /** Traite commande.client.validee ; un fait déjà consommé n'est pas rejoué. */
    @Transactional
    public void traiterValidation(CommandeClientValideeEvent event) {
        if (!processedEventService.marquerTraite(event.eventId())) {
            return;
        }

        // Le catalogue fige les prix dans le payload avant publication.
        CommandePayload enrichi = enrichirAvecPrix(event.commande());
        Resultat resultat = reserver(event.commande());

        if (resultat.reservee()) {
            publisher.publierReservee(CommandeProduitReserveeEvent.depuis(
                    event, enrichi, resultat.reservationId()));
            log.info("[Saga] produit.reservee publié : commandeId={} reservationId={} prixTotal={}",
                    event.commande().id(), resultat.reservationId(), enrichi.prixTotal());
        } else {
            publisher.publierRefusee(CommandeProduitRefuseeEvent.depuis(
                    event, enrichi, resultat.motif()));
            log.info("[Saga] produit.refusee publié : commandeId={} motif={}",
                    event.commande().id(), resultat.motif());
        }
    }

    /** Rend le stock une seule fois, si une réservation acquise existe. */
    @Transactional
    public void traiterAnnulation(CommandeAnnuleeEvent event) {
        if (!processedEventService.marquerTraite(event.eventId())) {
            return;
        }
        liberer(event.commande());
    }

    /** Vérifie et débite le stock, puis enregistre la réservation. */
    private Resultat reserver(CommandePayload commande) {
        Long commandeId = commande.id();

        // Un fait refabriqué avec un nouvel eventId ne doit pas débiter deux fois.
        if (reservationRepository.existsByCommandeId(commandeId)) {
            log.info("[Saga] Réservation déjà acquise pour commandeId={} : rejeu ignoré", commandeId);
            return reservationRepository.findByCommandeId(commandeId)
                    .map(r -> new Resultat(true, r.getId(), null))
                    .orElseGet(() -> new Resultat(true, null, null));
        }

        // 1. Vérification de tous les produits avant tout débit.
        for (CommandePayload.LigneCommandePayload ligne : commande.lignesCommande()) {
            Produit produit = produitRepository.findById(ligne.produitId()).orElse(null);
            if (produit == null) {
                return new Resultat(false, null, "produit introuvable : " + ligne.produitId());
            }
            if (produit.getQteStock() < ligne.quantite()) {
                return new Resultat(false, null,
                        "stock insuffisant pour le produit " + ligne.produitId()
                                + " (demandé " + ligne.quantite()
                                + ", disponible " + produit.getQteStock() + ")");
            }
        }

        // 2. Débit, puis réservation, dans la même transaction.
        for (CommandePayload.LigneCommandePayload ligne : commande.lignesCommande()) {
            Produit produit = produitRepository.findById(ligne.produitId()).orElseThrow();
            produit.setQteStock(produit.getQteStock() - ligne.quantite());
        }

        Reservation reservation = new Reservation();
        reservation.setCommandeId(commandeId);
        reservation.setDateReservation(new Date());
        Reservation acquise = reservationRepository.save(reservation);

        log.info("[Saga] Stock réservé : commandeId={} reservationId={}", commandeId, acquise.getId());
        return new Resultat(true, acquise.getId(), null);
    }

    /** Recrédite le stock et passe la réservation à LIBEREE. */
    private void liberer(CommandePayload commande) {
        Long commandeId = commande.id();

        Reservation reservation = reservationRepository.findByCommandeId(commandeId)
                .filter(r -> r.getStatut() == StatutReservation.ACQUISE)
                .orElse(null);

        if (reservation == null) {
            log.info("[Saga] Aucune réservation à libérer pour commandeId={}", commandeId);
            return;
        }

        for (CommandePayload.LigneCommandePayload ligne : commande.lignesCommande()) {
            produitRepository.findById(ligne.produitId()).ifPresent(produit ->
                    produit.setQteStock(produit.getQteStock() + ligne.quantite()));
        }

        reservation.setStatut(StatutReservation.LIBEREE);
        log.info("[Saga] Stock libéré : commandeId={} reservationId={}",
                commandeId, reservation.getId());
    }

    /** Complète le payload avec les prix. */
    private CommandePayload enrichirAvecPrix(CommandePayload commande) {
        BigDecimal total = BigDecimal.ZERO;
        List<CommandePayload.LigneCommandePayload> enrichies = new ArrayList<>();
        for (CommandePayload.LigneCommandePayload ligne : commande.lignesCommande()) {
            Produit produit = produitRepository.findById(ligne.produitId()).orElse(null);
            if (produit == null) {
                enrichies.add(ligne);
                continue;
            }
            BigDecimal sousTotal = produit.getPrix().multiply(
                    BigDecimal.valueOf(ligne.quantite()));
            enrichies.add(new CommandePayload.LigneCommandePayload(
                    ligne.produitId(), ligne.quantite(), produit.getPrix(), sousTotal));
            total = total.add(sousTotal);
        }
        return commande.avecPrix(enrichies, total);
    }
}
