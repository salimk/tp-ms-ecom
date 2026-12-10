package com.ecom.commandesservice.feignClient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Lecture seule : commandes-service ne touche jamais au stock d'un autre
 * service. La réservation appartient à catalogue-service.
 */
@FeignClient(name = "catalogue-service")
public interface ProduitRequest {

    @GetMapping("/produits/{id}")
    ProduitDto getProduitById(@PathVariable("id") Long id);
}
