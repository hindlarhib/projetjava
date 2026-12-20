-- M4 uniquement. Demonstration locale XAMPP, sans donnees de production.
-- Une nouvelle execution conserve les soldes et les mouvements existants.
CREATE DATABASE IF NOT EXISTS m4_demo CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE m4_demo;

CREATE TABLE IF NOT EXISTS caisse (
 id_reparateur INT PRIMARY KEY,
 solde DECIMAL(14,2) NOT NULL DEFAULT 0
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS m4_mouvement (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 id_reparateur INT NOT NULL,
 jour DATE NOT NULL,
 operation ENUM('RECETTE','AJOUT','RETRAIT') NOT NULL,
 montant DECIMAL(14,2) NOT NULL,
 cree_le TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
 INDEX par_jour (jour,id_reparateur)
) ENGINE=InnoDB;

-- Ajouter seulement les comptes manquants.
INSERT INTO caisse (id_reparateur, solde)
SELECT d.id_reparateur, 0.00
FROM (SELECT 1 AS id_reparateur UNION ALL SELECT 2) AS d
WHERE NOT EXISTS (SELECT 1 FROM caisse c WHERE c.id_reparateur = d.id_reparateur);
