package com.ecom.commandesservice.dto;

import lombok.Value;

import java.io.Serializable;
import java.math.BigDecimal;

/** Ligne d'une commande avec ses prix figés. */
@Value
public class LigneCommandeDto implements Serializable {
    Long id;
    Long produitId;
    int quantite;
    BigDecimal prixUnitaire;
    BigDecimal sousTotal;
}
