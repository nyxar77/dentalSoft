package ma.dentalSoft.ui.controllers;

import ma.dentalSoft.domain.EtatDent;
import ma.dentalSoft.service.api.EtatDentService;
import ma.dentalSoft.ui.views.OdontogrammePanel;

import java.util.ArrayList;
import java.util.List;

public class OdontogrammeController {

    private final OdontogrammePanel view;
    private final EtatDentService service;

    private Long idDm;
    private List<EtatDent> etats = new ArrayList<>();

    public OdontogrammeController(OdontogrammePanel view, EtatDentService service) {
        this.view = view;
        this.service = service;

        view.getBtnCharger().addActionListener(e -> chargerDepuisChamp());
        view.setDentListener(this::modifierDent);
    }

    /** À appeler depuis InterfaceMedecin quand un patient / dossier est sélectionné. */
    public void chargerDossier(Long idDm) {
        try {
            this.etats = service.getOdontogramme(idDm);
            this.idDm = idDm;
            view.setIdDm(idDm);
            view.afficherOdontogramme(etats);
        } catch (Exception e) {
            view.afficherErreur("Impossible de charger l'odontogramme : " + e.getMessage());
        }
    }

    private void chargerDepuisChamp() {
        try {
            chargerDossier(Long.valueOf(view.getIdDmText()));
        } catch (NumberFormatException e) {
            view.afficherErreur("Veuillez saisir un ID de dossier médical valide (nombre entier).");
        }
    }

    private void modifierDent(Integer numDent) {
        try {
            if (idDm == null) {
                view.afficherErreur("Veuillez d'abord charger un dossier médical.");
                return;
            }
            EtatDent courant = etats.stream()
                    .filter(e -> e.getNumDent().equals(numDent))
                    .findFirst()
                    .orElseThrow();

            var saisie = view.demanderEtat(courant);
            if (saisie == null) {
                return;
            }
            service.mettreAJour(idDm, numDent, saisie.statut(), saisie.remarque());
            chargerDossier(idDm);
        } catch (Exception e) {
            view.afficherErreur("Erreur lors de la mise à jour de la dent : " + e.getMessage());
        }
    }
}