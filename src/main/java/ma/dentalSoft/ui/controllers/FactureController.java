package ma.dentalSoft.ui.controllers;

import java.util.List;
import java.util.Objects;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.dto.FactureCreateDTO;
import ma.dentalSoft.service.api.FactureService;

/**
 * Squelette du contrôleur MVC pour la gestion des factures et paiements.
 * Sera connecté au panneau Swing FacturationPanel (InterfaceSecretaire).
 */
public final class FactureController {

    private final FactureService factureService;

    public FactureController(FactureService factureService) {
        this.factureService = Objects.requireNonNull(factureService, "FactureService ne peut pas être null");
    }

    public List<Facture> listerFactures() {
        return factureService.findAll();
    }

    public Facture consulterFacture(Long idFacture) {
        return factureService.findById(idFacture);
    }

    public Facture creerFacture(FactureCreateDTO request) {
        return factureService.creerFacture(request);
    }
}
