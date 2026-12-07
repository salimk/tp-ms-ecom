-- Jeu de démonstration rejouable : la commande de démonstration est fusionnée
-- sur sa clé d'idempotence et ses lignes sont reconstruites à chaque démarrage.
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
