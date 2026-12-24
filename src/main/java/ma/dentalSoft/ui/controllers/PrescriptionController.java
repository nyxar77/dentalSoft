
package ma.dentalSoft.ui.controllers;

import ma.dentalSoft.domain.Prescription;
import ma.dentalSoft.service.api.PrescriptionService;
import ma.dentalSoft.ui.views.PrescriptionView;

import javax.swing.*;
import java.util.List;

public class PrescriptionController {

    private final PrescriptionView view;
    private final PrescriptionService service;

    private Integer selectedId;

    public PrescriptionController(
            PrescriptionView view,
            PrescriptionService service
    ) {
        this.view = view;
        this.service = service;

        initialiserEvenements();
        chargerPrescriptions();
    }

    private void initialiserEvenements() {

        view.getBtnAjouter().addActionListener(e -> ajouterPrescription());
        view.getBtnModifier().addActionListener(e -> modifierPrescription());
        view.getBtnSupprimer().addActionListener(e -> supprimerPrescription());
        view.getBtnVider().addActionListener(e -> viderFormulaire());

        view.getTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                selectionnerPrescription();
            }
        });
    }

    private void chargerPrescriptions() {
        try {
            List<Prescription> prescriptions = service.findAll();
            view.afficherPrescriptions(prescriptions);
        } catch (Exception e) {
            view.afficherErreur(
                    "Impossible de charger les prescriptions : " + e.getMessage()
            );
        }
    }

    private void ajouterPrescription() {
        try {
            Prescription prescription = lireFormulaire();

            if (prescription == null) return;

            service.save(prescription);

            view.afficherMessage("Prescription ajoutée avec succès !");
            viderFormulaire();
            chargerPrescriptions();

        } catch (NumberFormatException e) {
            view.afficherErreur("Les identifiants doivent être des nombres entiers.");
        } catch (Exception e) {
            view.afficherErreur(
                    "Erreur lors de l'ajout : " + e.getMessage()
            );
        }
    }

    private void modifierPrescription() {
        try {
            if (selectedId == null) {
                view.afficherErreur("Veuillez sélectionner une prescription.");
                return;
            }

            Prescription prescription = lireFormulaire();

            if (prescription == null) return;

            prescription.setId(selectedId);

            boolean updated = service.update(prescription);

            if (updated) {
                view.afficherMessage("Prescription modifiée avec succès !");
                viderFormulaire();
                chargerPrescriptions();
            } else {
                view.afficherErreur("Aucune modification effectuée.");
            }

        } catch (NumberFormatException e) {
            view.afficherErreur("Les identifiants doivent être des nombres entiers.");
        } catch (Exception e) {
            view.afficherErreur(
                    "Erreur lors de la modification : " + e.getMessage()
            );
        }
    }

    private void supprimerPrescription() {
        try {
            if (selectedId == null) {
                view.afficherErreur("Veuillez sélectionner une prescription.");
                return;
            }

            int confirmation = JOptionPane.showConfirmDialog(
                    view,
                    "Voulez-vous vraiment supprimer cette prescription ?",
                    "Confirmation",
                    JOptionPane.YES_NO_OPTION
            );

            if (confirmation == JOptionPane.YES_OPTION) {
                boolean deleted = service.deleteById(selectedId);

                if (deleted) {
                    view.afficherMessage("Prescription supprimée avec succès !");
                    viderFormulaire();
                    chargerPrescriptions();
                } else {
                    view.afficherErreur("Impossible de supprimer cette prescription.");
                }
            }

        } catch (Exception e) {
            view.afficherErreur(
                    "Erreur lors de la suppression : " + e.getMessage()
            );
        }
    }

    private Prescription lireFormulaire() {

        String posologie = view.getPosologie();
        String idOrdonnance = view.getIdOrdonnance();
        String idMedicament = view.getIdMedicament();

        if (posologie.isEmpty() || idOrdonnance.isEmpty()
                || idMedicament.isEmpty()) {
            view.afficherErreur("Tous les champs sont obligatoires.");
            return null;
        }

        int ordonnanceId = Integer.parseInt(idOrdonnance);
        int medicamentId = Integer.parseInt(idMedicament);

        if (ordonnanceId <= 0 || medicamentId <= 0) {
            view.afficherErreur("Les identifiants doivent être positifs.");
            return null;
        }

        return Prescription.builder()
                .posologie(posologie)
                .idOrdonnance(ordonnanceId)
                .idMedicament(medicamentId)
                .build();
    }

    private void selectionnerPrescription() {

        int row = view.getTable().getSelectedRow();

        if (row == -1) {
            selectedId = null;
            return;
        }

        selectedId = (Integer) view.getTable().getValueAt(row, 0);

        String posologie = view.getTable().getValueAt(row, 1).toString();
        String idOrdonnance = view.getTable().getValueAt(row, 2).toString();
        String idMedicament = view.getTable().getValueAt(row, 3).toString();

        view.remplirChamps(posologie, idOrdonnance, idMedicament);
    }

    private void viderFormulaire() {
        selectedId = null;
        view.viderChamps();
    }
}
