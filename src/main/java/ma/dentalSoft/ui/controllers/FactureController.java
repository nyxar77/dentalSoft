package ma.dentalSoft.ui.controllers;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.domain.StatutFacture;
import ma.dentalSoft.dto.CaisseSummaryDTO;
import ma.dentalSoft.dto.FactureCreateDTO;
import ma.dentalSoft.dto.FactureDetailsDTO;
import ma.dentalSoft.dto.PaiementDTO;
import ma.dentalSoft.service.api.FactureService;

/**
 * Contrôleur MVC pour la gestion des factures, paiements, caisse et export PDF.
 * Connecté au panneau Swing {@code FacturationPanel}.
 */
public final class FactureController {

    private final FactureService factureService;

    public FactureController(FactureService factureService) {
        this.factureService = Objects.requireNonNull(factureService, "FactureService ne peut pas être null");
    }

    public List<Facture> listerFactures() {
        return factureService.findAll();
    }

    public List<Facture> listerParStatut(StatutFacture statut) {
        return factureService.findByStatut(statut);
    }

    public List<Facture> listerImpayees() {
        return factureService.findImpayees();
    }

    public List<Facture> listerParPeriode(LocalDate dateDebut, LocalDate dateFin) {
        return factureService.findByPeriode(dateDebut, dateFin);
    }

    public Facture consulterFacture(Long idFacture) {
        return factureService.findById(idFacture);
    }

    public FactureDetailsDTO consulterDetailsFacture(Long idFacture) {
        return factureService.getFactureDetails(idFacture);
    }

    public Facture creerFacture(FactureCreateDTO request) {
        return factureService.creerFacture(request);
    }

    public Facture genererFactureDepuisConsultation(Long idConsultation) {
        return factureService.genererFactureDepuisConsultation(idConsultation);
    }

    public BigDecimal calculerMontantConsultation(Long idConsultation) {
        return factureService.calculerMontantConsultation(idConsultation);
    }

    public Facture enregistrerPaiement(PaiementDTO paiement) {
        return factureService.enregistrerPaiement(paiement);
    }

    public CaisseSummaryDTO calculerResumeCaisse() {
        return factureService.calculerResumeCaisse();
    }

    public CaisseSummaryDTO calculerResumeCaisse(LocalDate dateDebut, LocalDate dateFin) {
        return factureService.calculerResumeCaisse(dateDebut, dateFin);
    }

    public List<Consultation> listerConsultationsFacturables() {
        return factureService.findConsultationsFacturables();
    }

    public Path exporterFacturePdf(Long idFacture, Path destinationPath) {
        return factureService.exporterFacturePdf(idFacture, destinationPath);
    }
}
