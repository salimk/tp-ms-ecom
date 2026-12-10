package com.ecom.catalogueservice.service;

import com.ecom.catalogueservice.entite.Produit;
import com.ecom.catalogueservice.entite.Reservation;
import com.ecom.catalogueservice.entite.StatutReservation;
import com.ecom.catalogueservice.repository.ProduitRepository;
import com.ecom.catalogueservice.repository.ReservationRepository;
import com.ecom.contratevent.commun.CommandePayload;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Réservation du stock d'une commande, en une seule transaction :
 * vérification globale, débit et insertion de la réservation sont atomiques.
 */
@Slf4j
@Service
@AllArgsConstructor
public class ReservationService {

    /** Résultat d'une réservation : acquise (avec son id) ou refusée (avec son motif). */
    public record Resultat(boolean reservee, Long reservationId, String motif) {}

    private final ProduitRepository produitRepository;
    private final ReservationRepository reservationRepository;

    @Transactional
    public Resultat reserver(CommandePayload commande) {
        Long commandeId = commande.id();

        // Réjeu : la réservation existe déjà, le stock ne doit pas être redébité.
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

    /**
     * Libère une réservation acquise : le stock débité est recrédité et la
     * réservation passe en {@code LIBEREE}. Sans réservation acquise, cas
     * nominal d'une annulation avant réservation, il n'y a rien à rendre.
     *
     * @return {@code true} si un débit a été compensé
     */
    @Transactional
    public boolean liberer(CommandePayload commande) {
        Long commandeId = commande.id();

        Reservation reservation = reservationRepository.findByCommandeId(commandeId)
                .filter(r -> r.getStatut() == StatutReservation.ACQUISE)
                .orElse(null);

        if (reservation == null) {
            log.info("[Saga] Aucune réservation à libérer pour commandeId={}", commandeId);
            return false;
        }

        for (CommandePayload.LigneCommandePayload ligne : commande.lignesCommande()) {
            produitRepository.findById(ligne.produitId()).ifPresent(produit ->
                    produit.setQteStock(produit.getQteStock() + ligne.quantite()));
        }

        reservation.setStatut(StatutReservation.LIBEREE);
        log.info("[Saga] Stock libéré : commandeId={} reservationId={}",
                commandeId, reservation.getId());
        return true;
    }

    /** Complète le payload avec les prix, dont catalogue-service est propriétaire. */
    public CommandePayload enrichirAvecPrix(CommandePayload commande) {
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
