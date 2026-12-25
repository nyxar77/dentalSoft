-- Schéma de la base de données DentalSoft.
CREATE SCHEMA IF NOT EXISTS dentalsoft
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE dentalsoft;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS certificats;
DROP TABLE IF EXISTS prescriptions;
DROP TABLE IF EXISTS medicaments;
DROP TABLE IF EXISTS ordonnances;
DROP TABLE IF EXISTS ligne_consultations;
DROP TABLE IF EXISTS actes;
DROP TABLE IF EXISTS factures;
DROP TABLE IF EXISTS consultations;
DROP TABLE IF EXISTS rdv;
DROP TABLE IF EXISTS antecedents;
DROP TABLE IF EXISTS dossier_medical;
DROP TABLE IF EXISTS patients;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS mouvements_stock;
DROP TABLE IF EXISTS fournitures;
DROP TABLE IF EXISTS documents_medicaux;
DROP TABLE IF EXISTS etat_dents;

SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE users (
                       id           INT          NOT NULL AUTO_INCREMENT,
                       nom          VARCHAR(100) NOT NULL,
                       email        VARCHAR(150) NOT NULL,
                       mot_de_passe VARCHAR(255) NOT NULL,
                       role         VARCHAR(20)  NOT NULL,
                       specialite   VARCHAR(100) NULL, -- Uniquement pour role = 'MEDECIN'
                       CONSTRAINT pk_users PRIMARY KEY (id),
                       CONSTRAINT uq_users_email UNIQUE (email),
                       CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'MEDECIN', 'SECRETAIRE'))
);

CREATE TABLE patients (
                          id_p     INT          NOT NULL AUTO_INCREMENT,
                          nom_p    VARCHAR(100) NOT NULL,
                          prenom_p VARCHAR(100) NOT NULL,
                          age      INT          NOT NULL,
                          email    VARCHAR(150) NULL,
                          tel      VARCHAR(30)  NULL,
                          photo    VARCHAR(255) NULL,
                          CONSTRAINT pk_patients PRIMARY KEY (id_p),
                          CONSTRAINT uq_patients_email UNIQUE (email),
                          CONSTRAINT chk_patients_age CHECK (age >= 0)
);

CREATE TABLE dossier_medical (
                                 id_dm               INT  NOT NULL AUTO_INCREMENT,
                                 date_creation       DATE NOT NULL,
                                 id_patient          INT  NOT NULL,
                                 id_medecin_traitant INT  NOT NULL,
                                 CONSTRAINT pk_dossier_medical PRIMARY KEY (id_dm),
                                 CONSTRAINT uq_dossier_patient UNIQUE (id_patient),
                                 CONSTRAINT fk_dm_patient FOREIGN KEY (id_patient) REFERENCES patients(id_p) ON DELETE RESTRICT,
                                 CONSTRAINT fk_dm_medecin FOREIGN KEY (id_medecin_traitant) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE TABLE antecedents (
                             id          INT          NOT NULL AUTO_INCREMENT,
                             type        VARCHAR(100) NOT NULL,
                             description TEXT         NULL,
                             id_dm       INT          NOT NULL,
                             CONSTRAINT pk_antecedents PRIMARY KEY (id),
                             CONSTRAINT fk_antecedent_dm FOREIGN KEY (id_dm) REFERENCES dossier_medical(id_dm) ON DELETE CASCADE
);

CREATE TABLE rdv (
                     id_rdv        INT          NOT NULL AUTO_INCREMENT,
                     date          DATE         NOT NULL,
                     heure         TIME         NOT NULL,
                     motif         VARCHAR(255) NULL,
                     statut        VARCHAR(20)  NOT NULL DEFAULT 'PLANIFIE',
                     id_secretaire INT          NOT NULL,
                     id_medecin    INT          NOT NULL,
                     id_dm         INT          NOT NULL,
                     CONSTRAINT pk_rdv PRIMARY KEY (id_rdv),
                     CONSTRAINT chk_rdv_statut CHECK (statut IN ('PLANIFIE', 'CONFIRME', 'ANNULE', 'TERMINE')),
                     CONSTRAINT fk_rdv_secretaire FOREIGN KEY (id_secretaire) REFERENCES users(id) ON DELETE RESTRICT,
                     CONSTRAINT fk_rdv_medecin    FOREIGN KEY (id_medecin)    REFERENCES users(id) ON DELETE RESTRICT,
                     CONSTRAINT fk_rdv_dm         FOREIGN KEY (id_dm)         REFERENCES dossier_medical(id_dm) ON DELETE RESTRICT
);

CREATE INDEX idx_rdv_medecin_date_heure ON rdv (id_medecin, date, heure);

CREATE TABLE consultations (
                               id_consultation   INT          NOT NULL AUTO_INCREMENT,
                               date_consultation DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               note_medecin      TEXT         NULL,
                               statut            VARCHAR(20)  NOT NULL DEFAULT 'EN_COURS',
                               id_patient        INT          NOT NULL,
                               id_medecin        INT          NOT NULL,
                               id_dm             INT          NULL,
                               id_rdv            INT          NULL, -- NULL = consultation sans rendez-vous
                               CONSTRAINT pk_consultations PRIMARY KEY (id_consultation),
                               CONSTRAINT uq_consultations_rdv UNIQUE (id_rdv),
                               CONSTRAINT chk_consult_statut CHECK (statut IN ('EN_COURS', 'TERMINEE', 'ANNULEE')),
                               CONSTRAINT fk_consult_patient FOREIGN KEY (id_patient) REFERENCES patients(id_p) ON DELETE RESTRICT,
                               CONSTRAINT fk_consult_medecin FOREIGN KEY (id_medecin) REFERENCES users(id)      ON DELETE RESTRICT,
                               CONSTRAINT fk_consult_dm      FOREIGN KEY (id_dm)      REFERENCES dossier_medical(id_dm) ON DELETE RESTRICT,
                               CONSTRAINT fk_consult_rdv     FOREIGN KEY (id_rdv)     REFERENCES rdv(id_rdv)    ON DELETE RESTRICT
);

CREATE INDEX idx_consultations_patient ON consultations (id_patient);
CREATE INDEX idx_consultations_medecin ON consultations (id_medecin);
CREATE INDEX idx_consultations_statut  ON consultations (statut);

CREATE TABLE factures (
                          id              INT            NOT NULL AUTO_INCREMENT,
                          montant_total   DECIMAL(10, 2) NOT NULL,
                          montant_paye    DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
                          date            DATE           NOT NULL,
                          statut          VARCHAR(20)    NOT NULL DEFAULT 'NON_PAYEE',
                          id_consultation INT            NOT NULL,
                          CONSTRAINT pk_factures PRIMARY KEY (id),
                          CONSTRAINT uq_factures_consultation UNIQUE (id_consultation),
                          CONSTRAINT chk_factures_statut CHECK (statut IN ('NON_PAYEE', 'PARTIELLE', 'PAYEE')),
                          CONSTRAINT chk_factures_montants CHECK (montant_total >= 0 AND montant_paye >= 0 AND montant_paye <= montant_total),
                          CONSTRAINT fk_facture_consult FOREIGN KEY (id_consultation) REFERENCES consultations(id_consultation) ON DELETE RESTRICT
);

CREATE TABLE actes (
                       id_acte           INT            NOT NULL AUTO_INCREMENT,
                       code              VARCHAR(30)    NOT NULL,
                       libelle           VARCHAR(200)   NOT NULL,
                       description       TEXT           NULL,
                       prix_de_base      DECIMAL(10, 2) NOT NULL,
                       duree_estimee_min INT            NULL,
                       actif             BOOLEAN        NOT NULL DEFAULT TRUE,
                       CONSTRAINT pk_actes PRIMARY KEY (id_acte),
                       CONSTRAINT uq_actes_code UNIQUE (code),
                       CONSTRAINT chk_actes_prix CHECK (prix_de_base >= 0),
                       CONSTRAINT chk_actes_duree CHECK (duree_estimee_min IS NULL OR duree_estimee_min > 0)
);

CREATE INDEX idx_actes_libelle ON actes (libelle);

CREATE TABLE ligne_consultations (
                                     id_ligne        INT            NOT NULL AUTO_INCREMENT,
                                     prix_patient    DECIMAL(10, 2) NOT NULL,
                                     num_dent        INT            NULL, -- numérotation FDI (11-48)
                                     quantite        INT            NOT NULL DEFAULT 1,
                                     id_consultation INT            NOT NULL,
                                     id_acte         INT            NOT NULL,
                                     CONSTRAINT pk_ligne_consultations PRIMARY KEY (id_ligne),
                                     CONSTRAINT chk_lc_prix CHECK (prix_patient >= 0),
                                     CONSTRAINT chk_lc_quantite CHECK (quantite > 0),
                                     CONSTRAINT chk_lc_num_dent CHECK (num_dent IS NULL OR num_dent BETWEEN 11 AND 48),
                                     CONSTRAINT fk_lc_consult FOREIGN KEY (id_consultation) REFERENCES consultations(id_consultation) ON DELETE CASCADE,
                                     CONSTRAINT fk_lc_acte    FOREIGN KEY (id_acte)         REFERENCES actes(id_acte)                 ON DELETE RESTRICT
);

CREATE INDEX idx_lc_consultation ON ligne_consultations (id_consultation);

CREATE TABLE ordonnances (
                             id              INT  NOT NULL AUTO_INCREMENT,
                             date            DATE NOT NULL,
                             id_consultation INT  NOT NULL,
                             CONSTRAINT pk_ordonnances PRIMARY KEY (id),
                             CONSTRAINT fk_ordonnance_consult FOREIGN KEY (id_consultation) REFERENCES consultations(id_consultation) ON DELETE RESTRICT
);

CREATE TABLE medicaments (
                             id          INT            NOT NULL AUTO_INCREMENT,
                             nom         VARCHAR(150)   NOT NULL,
                             fournisseur VARCHAR(150)   NULL,
                             prix_estime DECIMAL(10, 2) NOT NULL,
                             CONSTRAINT pk_medicaments PRIMARY KEY (id),
                             CONSTRAINT chk_medicaments_prix CHECK (prix_estime >= 0)
);

CREATE TABLE prescriptions (
                               id            INT          NOT NULL AUTO_INCREMENT,
                               posologie     VARCHAR(255) NOT NULL,
                               id_ordonnance INT          NOT NULL,
                               id_medicament INT          NOT NULL,
                               CONSTRAINT pk_prescriptions PRIMARY KEY (id),
                               CONSTRAINT fk_presc_ordonnance FOREIGN KEY (id_ordonnance) REFERENCES ordonnances(id) ON DELETE CASCADE,
                               CONSTRAINT fk_presc_medicament FOREIGN KEY (id_medicament) REFERENCES medicaments(id) ON DELETE RESTRICT
);

CREATE TABLE certificats (
                             id              INT  NOT NULL AUTO_INCREMENT,
                             date            DATE NOT NULL,
                             contenu         TEXT NOT NULL,
                             duree_repos     INT  NOT NULL,
                             id_consultation INT  NOT NULL,
                             CONSTRAINT pk_certificats PRIMARY KEY (id),
                             CONSTRAINT chk_certificats_duree CHECK (duree_repos >= 0),
                             CONSTRAINT fk_certificat_consult FOREIGN KEY (id_consultation) REFERENCES consultations(id_consultation) ON DELETE RESTRICT
);
CREATE TABLE etat_dents (
                            id        INT         NOT NULL AUTO_INCREMENT,
                            num_dent  INT         NOT NULL,
                            statut    VARCHAR(20) NOT NULL DEFAULT 'SAINE',
                            remarque  TEXT        NULL,
                            date_maj  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                            id_dm     INT         NOT NULL,
                            CONSTRAINT pk_etat_dents PRIMARY KEY (id),
                            CONSTRAINT uq_etat_dent UNIQUE (id_dm, num_dent),
                            CONSTRAINT chk_etat_statut CHECK (statut IN ('SAINE','CARIEE','TRAITEE','ABSENTE','COURONNEE','IMPLANT')),
                            CONSTRAINT chk_etat_num_dent CHECK (num_dent BETWEEN 11 AND 48),
                            CONSTRAINT fk_etat_dent_dm FOREIGN KEY (id_dm) REFERENCES dossier_medical(id_dm) ON DELETE CASCADE
);

CREATE TABLE documents_medicaux (
                                    id             INT          NOT NULL AUTO_INCREMENT,
                                    titre          VARCHAR(200) NOT NULL,
                                    type           VARCHAR(30)  NOT NULL,
                                    date_ajout     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                    chemin_fichier VARCHAR(500) NOT NULL,
                                    description    TEXT         NULL,
                                    id_dm          INT          NOT NULL,
                                    CONSTRAINT pk_documents_medicaux PRIMARY KEY (id),
                                    CONSTRAINT chk_doc_type CHECK (type IN ('RADIO_PANORAMIQUE','RADIO_RETRO','BILAN','CONSENTEMENT','AUTRE')),
                                    CONSTRAINT fk_doc_dm FOREIGN KEY (id_dm) REFERENCES dossier_medical(id_dm) ON DELETE CASCADE
);

CREATE TABLE fournitures (
                             id             INT            NOT NULL AUTO_INCREMENT,
                             nom            VARCHAR(150)   NOT NULL,
                             categorie      VARCHAR(20)    NOT NULL,
                             quantite_stock INT            NOT NULL DEFAULT 0,
                             seuil_alerte   INT            NOT NULL DEFAULT 0,
                             fournisseur    VARCHAR(150)   NULL,
                             prix_unitaire  DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
                             CONSTRAINT pk_fournitures PRIMARY KEY (id),
                             CONSTRAINT chk_four_categorie CHECK (categorie IN ('CONSOMMABLE','INSTRUMENT','MATERIAU')),
                             CONSTRAINT chk_four_valeurs CHECK (quantite_stock >= 0 AND seuil_alerte >= 0 AND prix_unitaire >= 0)
);

CREATE TABLE mouvements_stock (
                                  id             INT          NOT NULL AUTO_INCREMENT,
                                  type           VARCHAR(10)  NOT NULL,
                                  quantite       INT          NOT NULL,
                                  date_mouvement DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                  motif          VARCHAR(255) NULL,
                                  id_fourniture  INT          NOT NULL,
                                  id_user        INT          NOT NULL,
                                  CONSTRAINT pk_mouvements_stock PRIMARY KEY (id),
                                  CONSTRAINT chk_mvt_type CHECK (type IN ('ENTREE','SORTIE')),
                                  CONSTRAINT chk_mvt_quantite CHECK (quantite > 0),
                                  CONSTRAINT fk_mvt_fourniture FOREIGN KEY (id_fourniture) REFERENCES fournitures(id) ON DELETE RESTRICT,
                                  CONSTRAINT fk_mvt_user       FOREIGN KEY (id_user)       REFERENCES users(id)       ON DELETE RESTRICT
);

INSERT INTO fournitures (nom, categorie, quantite_stock, seuil_alerte, fournisseur, prix_unitaire) VALUES
                                                                                                       ('Gants nitrile (boîte de 100)', 'CONSOMMABLE', 40, 10, 'MedSupply Maroc', 45.00),
                                                                                                       ('Masques chirurgicaux (boîte de 50)', 'CONSOMMABLE', 8, 10, 'MedSupply Maroc', 30.00),
                                                                                                       ('Anesthésique articaïne (boîte)', 'CONSOMMABLE', 5, 5, 'DentaPharma', 220.00),
                                                                                                       ('Composite A2 (seringue)', 'MATERIAU', 12, 4, 'DentaPharma', 180.00),
                                                                                                       ('Ciment verre ionomère', 'MATERIAU', 3, 4, 'DentaPharma', 140.00);

-- Données initiales de démonstration (Utilisateurs, Patients, Médicaments)
INSERT INTO users (id, nom, email, mot_de_passe, role, specialite) VALUES
    (1, 'Admin Principal',  'admin@dentalsoft.ma',      'admin123',  'ADMIN',      NULL),
    (2, 'Dr. Salma Bennani', 'salma@dentalsoft.ma',     'medecin123','MEDECIN',    'Orthodontie'),
    (3, 'Nadia Tazi',       'secretaire@dentalsoft.ma', 'sec123',    'SECRETAIRE', NULL);

INSERT INTO patients (id_p, nom_p, prenom_p, age, email, tel, photo) VALUES
    (1, 'Alami',   'Youssef', 29, 'youssef.alami@example.com', '0661122334', NULL),
    (2, 'Chraibi', 'Kenza',   34, 'kenza.chraibi@example.com', '0662233445', NULL),
    (3, 'Idrissi', 'Mehdi',   22, 'mehdi.idrissi@example.com', '0663344556', NULL);

INSERT INTO medicaments (id, nom, fournisseur, prix_estime) VALUES
    (1, 'Amoxicilline 1g',  'Laprophan', 45.00),
    (2, 'Paracétamol 1000', 'Sothema',   15.50),
    (3, 'Ibuprofène 400mg', 'Cooper',    28.00);

-- Catalogue d'actes de démonstration (Personne 5)
INSERT INTO actes (id_acte, code, libelle, description, prix_de_base, duree_estimee_min, actif) VALUES
                                                                                                    (1,  'CONS_INIT',   'Consultation initiale',           'Examen clinique et diagnostic initial',                    150.00,  30, TRUE),
                                                                                                    (2,  'RADIO_PAN',   'Radiographie panoramique',        'Cliché panoramique numérique',                             250.00,  15, TRUE),
                                                                                                    (3,  'DETARTRAGE',  'Détartrage',                      'Détartrage et polissage',                                  200.00,  45, TRUE),
                                                                                                    (4,  'OBT_COMP',    'Obturation composite',            'Restauration en composite (1 face)',                       300.00,  40, TRUE),
                                                                                                    (5,  'OBT_AMAL',    'Obturation amalgame',             'Restauration en amalgame',                                 250.00,  35, TRUE),
                                                                                                    (6,  'EXT_SIMPLE',  'Extraction simple',               'Extraction dentaire simple',                               350.00,  30, TRUE),
                                                                                                    (7,  'EXT_CHIR',    'Extraction chirurgicale',         'Extraction chirurgicale avec alvéolectomie',               600.00,  60, TRUE),
                                                                                                    (8,  'DEVITAL',     'Dévitalisation',                  'Traitement endodontique (1 canal)',                        500.00,  60, TRUE),
                                                                                                    (9,  'COURONNE',    'Couronne céramo-métallique',      'Couronne céramique sur infrastructure métallique',        1800.00, 90, TRUE),
                                                                                                    (10, 'IMPLANT',     'Pose d''implant',                 'Pose d''un implant dentaire (hors prothèse)',             3500.00, 90, TRUE),
                                                                                                    (11, 'BLANCHIMENT', 'Blanchiment dentaire',            'Blanchiment au fauteuil',                                  800.00,  60, TRUE),
                                                                                                    (12, 'SCELLEMENT',  'Scellement de sillons',           'Scellement préventif des sillons',                         150.00,  20, TRUE);

-- Consultations de démonstration (Personne 5) : toutes SANS rendez-vous (id_rdv NULL), une par statut
-- (la consultation n°4 est une 2e consultation TERMINEE, utile pour tester la facturation).
INSERT INTO consultations (id_consultation, date_consultation, note_medecin, statut, id_patient, id_medecin, id_dm, id_rdv) VALUES
    (1, '2026-12-14 09:30:00', 'Douleur persistante sur la molaire inférieure droite, examen en cours.',          'EN_COURS', 1, 2, NULL, NULL),
    (2, '2026-12-10 10:00:00', 'Détartrage complet et obturation de la 16. Contrôle dans 6 mois.',                 'TERMINEE', 2, 2, NULL, NULL),
    (3, '2026-12-11 14:15:00', 'Consultation annulée : le patient a quitté le cabinet avant le début des soins.',  'ANNULEE',  3, 2, NULL, NULL),
    (4, '2026-12-12 11:00:00', 'Extraction de la dent de sagesse 38 après examen clinique.',                       'TERMINEE', 1, 2, NULL, NULL);

-- Lignes d'actes de démonstration (prix_patient peut différer du prix de base : ex. remise sur le détartrage).
INSERT INTO ligne_consultations (id_ligne, prix_patient, num_dent, quantite, id_consultation, id_acte) VALUES
    (1, 150.00, NULL, 1, 1, 1),   -- EN_COURS : consultation initiale
    (2, 180.00, NULL, 1, 2, 3),   -- TERMINEE : détartrage (remise de 20 DH)
    (3, 300.00, 16,   1, 2, 4),   -- TERMINEE : obturation composite sur la 16
    (4, 150.00, NULL, 1, 4, 1),   -- TERMINEE : consultation initiale
    (5, 350.00, 38,   1, 4, 6);   -- TERMINEE : extraction simple de la 38
