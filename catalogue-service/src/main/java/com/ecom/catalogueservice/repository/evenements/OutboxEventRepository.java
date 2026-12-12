package com.ecom.catalogueservice.repository.evenements;

import com.ecom.catalogueservice.entite.evenements.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    /** Lignes en attente plus vieilles que la limite. */
    List<OutboxEvent> findByStatutAndCreeLeBefore(int statut, Instant limite);

    /** Acquitte la ligne sans la charger. */
    @Modifying
    @Query("update OutboxEvent e set e.statut = :statut, e.envoyeLe = :envoyeLe "
            + "where e.eventId = :eventId")
    int marquerEnvoye(@Param("eventId") UUID eventId,
                      @Param("statut") int statut,
                      @Param("envoyeLe") Instant envoyeLe);
}
