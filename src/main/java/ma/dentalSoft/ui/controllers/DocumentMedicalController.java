package ma.dentalSoft.ui.controllers;

import ma.dentalSoft.domain.DocumentMedical;
import ma.dentalSoft.service.api.DocumentMedicalService;
import ma.dentalSoft.ui.views.DocumentsMedicauxPanel;

import java.util.ArrayList;
import java.util.List;

public class DocumentMedicalController {

    private final DocumentsMedicauxPanel view;
    private final DocumentMedicalService service;

    private Long idDm;
    private List<DocumentMedical> documents = new ArrayList<>();

    public DocumentMedicalController(DocumentsMedicauxPanel view, DocumentMedicalService service) {
        this.view = view;
        this.service = service;
        initialiserEvenements();
    }

    /** À appeler depuis InterfaceMedecin quand un patient / dossier est sélectionné. */
    public void chargerDossier(Long idDm) {
        this.idDm = idDm;
        view.setIdDm(idDm);
        rechercher();
    }

    private void initialiserEvenements() {
        view.getBtnCharger().addActionListener(e -> chargerDepuisChamp());
        view.getBtnRechercher().addActionListener(e -> rechercher());
        view.getBtnImporter().addActionListener(e -> importer());
        view.getBtnModifier().addActionListener(e -> modifier());
        view.getBtnSupprimer().addActionListener(e -> supprimer());
        view.getBtnOuvrir().addActionListener(e -> ouvrir());

        view.getTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                afficherApercuSelection();
            }
        });
    }

    private void chargerDepuisChamp() {
        try {
            chargerDossier(Long.valueOf(view.getIdDmText()));
        } catch (NumberFormatException e) {
            view.afficherErreur("Veuillez saisir un ID de dossier médical valide (nombre entier).");
        }
    }

    private void rechercher() {
        try {
            if (idDm == null) {
                view.afficherErreur("Veuillez d'abord charger un dossier médical.");
                return;
            }
            documents = service.rechercher(idDm, view.getRecherche(), view.getTypeFiltre());
            view.afficherDocuments(documents);
            view.afficherApercu(null);
        } catch (Exception e) {
            view.afficherErreur("Impossible de charger les documents : " + e.getMessage());
        }
    }

    private void importer() {
        try {
            if (idDm == null) {
                view.afficherErreur("Veuillez d'abord charger un dossier médical.");
                return;
            }
            var saisie = view.demanderSaisie("Importer un document", null, true);
            if (saisie == null) {
                return;
            }
            service.importer(idDm, saisie.titre(), saisie.type(), saisie.description(), saisie.fichier());
            view.afficherMessage("Document importé avec succès !");
            rechercher();
        } catch (Exception e) {
            view.afficherErreur("Erreur lors de l'import : " + e.getMessage());
        }
    }

    private void modifier() {
        try {
            var document = documentSelectionne();
            if (document == null) {
                view.afficherErreur("Veuillez sélectionner un document.");
                return;
            }
            var saisie = view.demanderSaisie("Modifier le document", document, false);
            if (saisie == null) {
                return;
            }
            document.setTitre(saisie.titre());
            document.setType(saisie.type());
            document.setDescription(saisie.description().isEmpty() ? null : saisie.description());

            if (service.modifier(document)) {
                view.afficherMessage("Document modifié avec succès !");
            } else {
                view.afficherErreur("Aucune modification effectuée.");
            }
            rechercher();
        } catch (Exception e) {
            view.afficherErreur("Erreur lors de la modification : " + e.getMessage());
        }
    }

    private void supprimer() {
        try {
            var document = documentSelectionne();
            if (document == null) {
                view.afficherErreur("Veuillez sélectionner un document.");
                return;
            }
            if (!view.confirmer("Voulez-vous vraiment supprimer ce document ?")) {
                return;
            }
            if (service.supprimer(document.getId())) {
                view.afficherMessage("Document supprimé avec succès !");
            } else {
                view.afficherErreur("Impossible de supprimer ce document.");
            }
            rechercher();
        } catch (Exception e) {
            view.afficherErreur("Erreur lors de la suppression : " + e.getMessage());
        }
    }

    private void ouvrir() {
        try {
            var document = documentSelectionne();
            if (document == null) {
                view.afficherErreur("Veuillez sélectionner un document.");
                return;
            }
            view.ouvrirExterne(service.getFichier(document));
        } catch (Exception e) {
            view.afficherErreur("Impossible d'ouvrir le document : " + e.getMessage());
        }
    }

    private void afficherApercuSelection() {
        try {
            var document = documentSelectionne();
            view.afficherApercu(document == null ? null : service.getFichier(document));
        } catch (Exception e) {
            view.afficherApercu(null);
        }
    }

    private DocumentMedical documentSelectionne() {
        int row = view.getTable().getSelectedRow();
        if (row < 0 || row >= documents.size()) {
            return null;
        }
        return documents.get(row);
    }
}