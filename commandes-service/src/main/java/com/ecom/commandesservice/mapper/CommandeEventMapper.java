package com.ecom.commandesservice.mapper;

import com.ecom.commandesservice.entite.Commande;
import com.ecom.commandesservice.entite.LigneCommande;
import com.ecom.contratevent.commun.CommandePayload;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;
import java.util.Date;

/**
 * Seul endroit où l'entité JPA {@link Commande} devient un
 * {@link CommandePayload} : le contrat partagé ne connaît ni JPA ni Spring.
 */
@Mapper(componentModel = "spring")
public interface CommandeEventMapper {

    @Mapping(target = "statut", expression = "java(commande.getStatut().name())")
    CommandePayload toPayload(Commande commande);

    CommandePayload.LigneCommandePayload toLignePayload(LigneCommande ligne);

    default Instant map(Date date) {
        return date == null ? null : date.toInstant();
    }
}
