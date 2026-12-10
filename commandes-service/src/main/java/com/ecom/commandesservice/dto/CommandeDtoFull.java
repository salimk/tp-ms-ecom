package com.ecom.commandesservice.dto;

import com.ecom.commandesservice.enums.StatutCommande;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/** Vue enrichie : nom et e-mail du client, détail des produits, lus par OpenFeign. */
@Data
public class CommandeDtoFull implements Serializable {
    Long id;
    Long clientId;
    String clientName;
    String clientEmail;
    Date dateCommande;
    List<LigneCommandeDtoFull> lignesCommande;
    BigDecimal prixTotal;
    StatutCommande statut;
    /** Renseigné uniquement sur une commande annulée. */
    String motifAnnulation;
}