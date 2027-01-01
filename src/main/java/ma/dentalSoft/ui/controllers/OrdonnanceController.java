
package ma.dentalSoft.ui.controllers;

import ma.dentalSoft.config.ApplicationContext;
import ma.dentalSoft.domain.Ordonnance;
import ma.dentalSoft.domain.Prescription;
import ma.dentalSoft.domain.Medicament;

import ma.dentalSoft.service.api.OrdonnanceService;
import ma.dentalSoft.service.api.PrescriptionService;
import ma.dentalSoft.service.api.MedicamentService;

import ma.dentalSoft.service.export.OrdonnancePdfExporter;
import ma.dentalSoft.ui.views.OrdonnanceView;

import javax.swing.*;
import java.time.LocalDate;
import java.nio.file.Path;
import java.util.List;

public class OrdonnanceController {

    private final OrdonnanceView view;
    private final OrdonnanceService service;

    private Integer selectedId;

    public OrdonnanceController(
            OrdonnanceView view,
            OrdonnanceService service
    ) {
        this.view = view;
        this.service = service;

        initialiserEvenements();
        chargerOrdonnances();
    }

    private void initialiserEvenements() {

        view.getBtnAjouter().addActionListener(e -> ajouterOrdonnance());
        view.getBtnModifier().addActionListener(e -> modifierOrdonnance());
        view.getBtnSupprimer().addActionListener(e -> supprimerOrdonnance());
        view.getBtnVider().addActionListener(e -> viderFormulaire());
        view.getBtnExporterPdf().addActionListener(e -> exporterOrdonnancePdf());

        view.getTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                selectionnerOrdonnance();
            }
        });
    }

    private void chargerOrdonnances() {
        try {
            List<Ordonnance> ordonnances = service.findAll();
            view.afficherOrdonnances(ordonnances);

        } catch (Exception e) {
            view.afficherErreur(
                    "Impossible de charger les ordonnances : "
                            + e.getMessage()
            );
        }
    }

    private Ordonnance lireFormulaire() {

        String date = view.getDate();
        String idConsultation = view.getIdConsultation();

        if (date.isEmpty() || idConsultation.isEmpty()) {
            view.afficherErreur("Tous les champs sont obligatoires.");
            return null;
        }

        try {
            LocalDate dateOrdonnance = LocalDate.parse(date);
            int consultationId = Integer.parseInt(idConsultation);

            if (consultationId <= 0) {
                view.afficherErreur(
                        "L'ID consultation doit être positif."
                );
                return null;
            }

            return Ordonnance.builder()
                    .date(dateOrdonnance)
                    .idConsultation(consultationId)
                    .build();

        } catch (NumberFormatException e) {
            view.afficherErreur(
                    "L'ID consultation doit être un nombre entier."
            );
        } catch (Exception e) {
            view.afficherErreur(
                    "Date invalide. Format attendu : AAAA-MM-JJ."
            );
        }

        return null;
    }

    private void ajouterOrdonnance() {
        try {
            Ordonnance ordonnance = lireFormulaire();

            if (ordonnance == null) return;

            service.save(ordonnance);

            view.afficherMessage("Ordonnance ajoutée avec succès !");
            viderFormulaire();
            chargerOrdonnances();

        } catch (Exception e) {
            view.afficherErreur(
                    "Erreur lors de l'ajout : " + e.getMessage()
            );
        }
    }

    private void modifierOrdonnance() {
        try {
            if (selectedId == null) {
                view.afficherErreur(
                        "Veuillez sélectionner une ordonnance."
                );
                return;
            }

            Ordonnance ordonnance = lireFormulaire();

            if (ordonnance == null) return;

            ordonnance.setId(selectedId);

            if (service.update(ordonnance)) {
                view.afficherMessage(
                        "Ordonnance modifiée avec succès !"
                );
                viderFormulaire();
                chargerOrdonnances();
            } else {
                view.afficherErreur(
                        "Aucune modification effectuée."
                );
            }

        } catch (Exception e) {
            view.afficherErreur(
                    "Erreur lors de la modification : " + e.getMessage()
            );
        }
    }

    private void supprimerOrdonnance() {
        try {
            if (selectedId == null) {
                view.afficherErreur(
                        "Veuillez sélectionner une ordonnance."
                );
                return;
            }

            int confirmation = JOptionPane.showConfirmDialog(
                    view,
                    "Voulez-vous vraiment supprimer cette ordonnance ?",
                    "Confirmation",
                    JOptionPane.YES_NO_OPTION
            );

            if (confirmation == JOptionPane.YES_OPTION) {

                if (service.deleteById(selectedId)) {
                    view.afficherMessage(
                            "Ordonnance supprimée avec succès !"
                    );
                    viderFormulaire();
                    chargerOrdonnances();
                } else {
                    view.afficherErreur(
                            "Impossible de supprimer cette ordonnance."
                    );
                }
            }

        } catch (Exception e) {
            view.afficherErreur(
                    "Erreur lors de la suppression : " + e.getMessage()
            );
        }
    }

    private void selectionnerOrdonnance() {

        int row = view.getTable().getSelectedRow();

        if (row == -1) {
            selectedId = null;
            return;
        }

        selectedId = (Integer) view.getTable().getValueAt(row, 0);

        String date = view.getTable()
                .getValueAt(row, 1).toString();

        String idConsultation = view.getTable()
                .getValueAt(row, 2).toString();

        view.remplirChamps(date, idConsultation);
    }

    private void viderFormulaire() {
        selectedId = null;
        view.viderChamps();
    }

    // Export PDF d'une ordonnance
    private void exporterOrdonnancePdf() {

        try {
            if (selectedId == null) {
                view.afficherErreur(
                        "Veuillez sélectionner une ordonnance à exporter."
                );
                return;
            }

            // Récupération de l'ordonnance sélectionnée
            List<Ordonnance> ordonnances = service.findAll();

            Ordonnance ordonnance = ordonnances.stream()
                    .filter(o -> selectedId.equals(o.getId()))
                    .findFirst()
                    .orElse(null);

            if (ordonnance == null) {
                view.afficherErreur(
                        "Ordonnance introuvable."
                );
                return;
            }

            // Récupération des services
            ApplicationContext context = ApplicationContext.getInstance();

            PrescriptionService prescriptionService =
                    context.getBean(PrescriptionService.class);

            MedicamentService medicamentService =
                    context.getBean(MedicamentService.class);

            if (prescriptionService == null || medicamentService == null) {
                view.afficherErreur(
                        "Les services Prescription et Médicament sont indisponibles."
                );
                return;
            }

            // Récupération des données
            List<Prescription> prescriptions =
                    prescriptionService.findAll();

            List<Medicament> medicaments =
                    medicamentService.findAll();

            // Choix du fichier de destination
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Enregistrer l'ordonnance PDF");
            chooser.setSelectedFile(
                    new java.io.File("Ordonnance_" + selectedId + ".pdf")
            );

            int resultat = chooser.showSaveDialog(view);

            if (resultat != JFileChooser.APPROVE_OPTION) {
                return;
            }

            java.io.File fichier = chooser.getSelectedFile();

            if (!fichier.getName().toLowerCase().endsWith(".pdf")) {
                fichier = new java.io.File(
                        fichier.getAbsolutePath() + ".pdf"
                );
            }

            Path chemin = fichier.toPath();

            // Génération du PDF
            Path pdf = OrdonnancePdfExporter.export(
                    ordonnance,
                    prescriptions,
                    medicaments,
                    chemin
            );

            view.afficherMessage(
                    "Ordonnance exportée avec succès !\n\n"
                            + pdf.toAbsolutePath()
            );

        } catch (Exception e) {
            view.afficherErreur(
                    "Erreur lors de l'export PDF : " + e.getMessage()
            );
        }
    }
}
