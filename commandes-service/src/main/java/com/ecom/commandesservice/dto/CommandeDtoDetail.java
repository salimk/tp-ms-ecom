package com.ecom.commandesservice.dto;

import com.ecom.commandesservice.enums.StatutCommande;
import lombok.Value;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/** Vue d'une commande avec ses lignes, sur les seules références produit. */
@Value
public class CommandeDtoDetail implements Serializable {
    Long id;
    Long clientId;
    Date dateCommande;
    List<LigneCommandeDto> lignesCommande;
    BigDecimal prixTotal;
    StatutCommande statut;
    /** Renseigné uniquement sur une commande annulée. */
    String motifAnnulation;
}