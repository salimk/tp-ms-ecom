package com.ecom.commandesservice.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/** Ligne complétée par le nom, la description et le SKU lus sur le catalogue. */
@Data
public class LigneCommandeDtoFull implements Serializable {
    Long id;
    Long produitId;
    String produitNom;
    String produitDescription;
    String produitsku;
    int quantite;
    BigDecimal prixUnitaire;
    BigDecimal sousTotal;
}
