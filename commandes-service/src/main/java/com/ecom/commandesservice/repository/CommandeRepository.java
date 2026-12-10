package com.ecom.commandesservice.repository;

import com.ecom.commandesservice.entite.Commande;
import com.ecom.commandesservice.enums.StatutCommande;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;

@Repository
public interface CommandeRepository extends JpaRepository<Commande, Long> {
    Commande findCommandeById(Long numCommande);
    Optional<Commande> findCommandeByIdempotencyKey(String idempotencyKey);

    /**
     * Transition conditionnelle : la condition est dans le SQL, jamais dans
     * un {@code if} en mémoire. Retourne le nombre de lignes modifiées ;
     * {@code 0} = rejeu ou message trop tardif, ce n'est pas une erreur.
     */
    @Modifying
    @Query("UPDATE Commande c SET c.statut = :nouveau WHERE c.id = :id AND c.statut IN :attendus")
    int transitionner(@Param("id") Long id,
                      @Param("nouveau") StatutCommande nouveau,
                      @Param("attendus") Collection<StatutCommande> attendus);
}
