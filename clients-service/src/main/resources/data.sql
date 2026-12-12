-- Jeu de démonstration rejouable : identifiants fixes, fusionnés à chaque démarrage.
MERGE INTO client (id, name, email, etat) KEY (id) VALUES (1, 'Amin jamali', 'amine@email.com', 1);
MERGE INTO client (id, name, email, etat) KEY (id) VALUES (2, 'Jad Fahri', 'Jad@email.com', 2);
MERGE INTO client (id, name, email, etat) KEY (id) VALUES (3, 'khalil Salim', 'khalil@email.com', 0);
MERGE INTO client (id, name, email, etat) KEY (id) VALUES (4, 'Issam kamal', 'Issam@email.com', 1);

-- La séquence d'identité reprend après les identifiants du jeu de démonstration.
ALTER TABLE client ALTER COLUMN id RESTART WITH 5;
