package com.ecom.commandesservice.enums;

/**
 * États de la commande :
 * EN_ATTENTE_CLIENT → EN_ATTENTE_STOCK → CONFIRMEE, ou ANNULEE si refus.
 */
public enum StatutCommande {
    EN_ATTENTE_CLIENT,
    EN_ATTENTE_STOCK,
    CONFIRMEE,
    ANNULEE
}
