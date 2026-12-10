package com.ecom.contratevent.commun;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Snapshot immuable de la commande, transporté par chaque événement. Il est
 * complété au fil de la saga : le client y ajoute l'e-mail, le catalogue les
 * prix. Un consommateur n'a jamais besoin d'interroger un autre service.
 *
 * @param statut statut de la commande au moment de la publication
 */
public record CommandePayload(
        Long id,
        Long clientId,
        String emailClient,
        Instant dateCommande,
        List<LigneCommandePayload> lignesCommande,
        BigDecimal prixTotal,
        String statut
) {

    public record LigneCommandePayload(
            Long produitId,
            int quantite,
            BigDecimal prixUnitaire,
            BigDecimal sousTotal
    ) {}

    /** Copie immuable avec un autre statut. */
    public CommandePayload avecStatut(String nouveauStatut) {
        return new CommandePayload(
                id, clientId, emailClient, dateCommande,
                lignesCommande, prixTotal, nouveauStatut
        );
    }

    /** Copie immuable avec l'e-mail figé par clients-service. */
    public CommandePayload avecEmailClient(String email) {
        return new CommandePayload(
                id, clientId, email, dateCommande,
                lignesCommande, prixTotal, statut
        );
    }

    /** Copie immuable avec les prix figés par catalogue-service. */
    public CommandePayload avecPrix(List<LigneCommandePayload> lignes, BigDecimal total) {
        return new CommandePayload(
                id, clientId, emailClient, dateCommande,
                lignes, total, statut
        );
    }
}
