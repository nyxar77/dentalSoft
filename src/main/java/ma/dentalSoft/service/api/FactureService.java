package ma.dentalSoft.service.api;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.domain.StatutFacture;
import ma.dentalSoft.dto.CaisseSummaryDTO;
import ma.dentalSoft.dto.FactureCreateDTO;
import ma.dentalSoft.dto.FactureDetailsDTO;
import ma.dentalSoft.dto.PaiementDTO;

/**
 * Contrat de la couche Service pour le module Facturation, Paiements &amp; Caisse.
 */
public interface FactureService {

    List<Facture> findAll();

    Facture findById(Long idFacture);

    Optional<Facture> findByConsultationId(Long idConsultation);

    List<Facture> findByStatut(StatutFacture statut);

    List<Facture> findImpayees();

    List<Facture> findByPeriode(LocalDate dateDebut, LocalDate dateFin);

    Facture creerFacture(FactureCreateDTO request);

    /**
     * Génère automatiquement une facture pour une consultation en calculant
     * le montant total à partir de ses lignes d'actes ({@code ligne_consultations}).
     */
    Facture genererFactureDepuisConsultation(Long idConsultation);

    /**
     * Calcule la somme des lignes d'actes d'une consultation sans persister de facture.
     */
    BigDecimal calculerMontantConsultation(Long idConsultation);

    /**
     * Enregistre un paiement complet ou partiel sur une facture de façon transactionnelle
     * et met à jour son statut ({@code NON_PAYEE} -&gt; {@code PARTIELLE} -&gt; {@code PAYEE}).
     */
    Facture enregistrerPaiement(PaiementDTO paiement);

    /**
     * Calcule la synthèse de caisse globale (toutes factures confondues).
     */
    CaisseSummaryDTO calculerResumeCaisse();

    /**
     * Calcule la synthèse de caisse sur une période donnée (bornes incluses).
     */
    CaisseSummaryDTO calculerResumeCaisse(LocalDate dateDebut, LocalDate dateFin);

    /**
     * Charge les détails enrichis d'une facture (consultation, patient, actes).
     */
    FactureDetailsDTO getFactureDetails(Long idFacture);

    /**
     * Liste les consultations non annulées qui ne possèdent pas encore de facture.
     */
    List<Consultation> findConsultationsFacturables();

    /**
     * Exporte la facture au format PDF vers le chemin demandé.
     */
    Path exporterFacturePdf(Long idFacture, Path destinationPath);
}
