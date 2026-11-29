-- Jeu de démonstration idempotent : rejouable à chaque démarrage.
-- La colonne email_client est créée si elle n'existe pas encore (état V7). Elle sera
-- rendue NOT NULL par l'entité au jalon V8 (partie 5.2) ; la ligne de démonstration
-- porte donc déjà une valeur, ce qui rend la montée de schéma sans danger.
ALTER TABLE commande ADD COLUMN IF NOT EXISTS email_client VARCHAR(255);

MERGE INTO commande (idempotency_key, client_id, email_client, date_commande, prix_total, statut)
KEY (idempotency_key)
VALUES ('commande-demo-1', 1, 'demo@example.com', CURRENT_TIMESTAMP, 8297.48, 'CONFIRMEE');

DELETE FROM lignecommande
WHERE idcommande = (SELECT id FROM commande WHERE idempotency_key = 'commande-demo-1');

INSERT INTO lignecommande (idcommande, produit_id, quantite, prix_unitaire, sous_total)
SELECT id, 1, 1, 1199.00, 1199.00 FROM commande WHERE idempotency_key = 'commande-demo-1';

INSERT INTO lignecommande (idcommande, produit_id, quantite, prix_unitaire, sous_total)
SELECT id, 2, 2, 1299.99, 2599.98 FROM commande WHERE idempotency_key = 'commande-demo-1';

INSERT INTO lignecommande (idcommande, produit_id, quantite, prix_unitaire, sous_total)
SELECT id, 3, 3, 1499.50, 4498.50 FROM commande WHERE idempotency_key = 'commande-demo-1';
