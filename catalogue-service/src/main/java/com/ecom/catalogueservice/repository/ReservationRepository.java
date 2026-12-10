package com.ecom.catalogueservice.repository;

import com.ecom.catalogueservice.entite.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    Optional<Reservation> findByCommandeId(Long commandeId);

    boolean existsByCommandeId(Long commandeId);
}
