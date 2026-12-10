package com.ecom.catalogueservice.service;

import com.ecom.catalogueservice.entite.Produit;
import com.ecom.catalogueservice.repository.ProduitRepository;
import org.springframework.transaction.annotation.Transactional;
import com.ecom.catalogueservice.exception.RessourceIntrouvableException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProduitService {
    private final ProduitRepository produitRepository;

    public ProduitService(ProduitRepository produitRepository) {
        this.produitRepository = produitRepository;
    }

    public List<Produit> getAllProduits() {
        return produitRepository.findAll();
    }

    public Produit getProduitById(Long id) {
        return produitRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Identifiant introuvable"));
    }

    public Produit AjouterProduit(Produit produit) {
        return produitRepository.save(produit);
    }

    @Transactional
    public Produit modifierProduit(Long id, Produit nouveauProduit) {
        Produit produit = produitRepository.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Produit introuvable"));
        produit.setNom(nouveauProduit.getNom());
        produit.setDescription(nouveauProduit.getDescription());
        produit.setSku(nouveauProduit.getSku());
        produit.setPrix(nouveauProduit.getPrix());
        produit.setQteStock(nouveauProduit.getQteStock());
        return produitRepository.save(produit);
    }

    @Transactional
    public void supprimerProduit(Long id) {
        produitRepository.deleteById(id);
    }
}
