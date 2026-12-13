package ma.dentalSoft.ui.controllers;

import ma.dentalSoft.domain.Medicament;
import ma.dentalSoft.service.api.MedicamentService;
import ma.dentalSoft.ui.views.MedicamentView;

import javax.swing.*;
import java.math.BigDecimal;
import java.util.List;

public class MedicamentController {

    private final MedicamentView view;
    private final MedicamentService service;

    private Integer selectedId;

    public MedicamentController(
            MedicamentView view,
            MedicamentService service
    ) {
        this.view = view;
        this.service = service;

        initialiserEvenements();
        chargerMedicaments();
    }

    private void initialiserEvenements() {

        view.getBtnAjouter().addActionListener(e -> ajouterMedicament());

        view.getBtnModifier().addActionListener(e -> modifierMedicament());

        view.getBtnSupprimer().addActionListener(e -> supprimerMedicament());

        view.getBtnVider().addActionListener(e -> viderFormulaire());

        view.getTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                selectionnerMedicament();
            }
        });
    }

    private void chargerMedicaments() {
        try {
            List<Medicament> medicaments = service.findAll();
            view.afficherMedicaments(medicaments);
        } catch (Exception e) {
            view.afficherErreur("Impossible de charger les médicaments : " + e.getMessage());
        }
    }

    private void ajouterMedicament() {
        try {
            Medicament medicament = lireFormulaire();

            if (medicament == null) return;

            service.save(medicament);

            view.afficherMessage("Médicament ajouté avec succès !");
            viderFormulaire();
            chargerMedicaments();

        } catch (NumberFormatException e) {
            view.afficherErreur("Veuillez saisir un prix valide.");
        } catch (Exception e) {
            view.afficherErreur("Erreur lors de l'ajout : " + e.getMessage());
        }
    }

    private void modifierMedicament() {
        try {
            if (selectedId == null) {
                view.afficherErreur("Veuillez sélectionner un médicament.");
                return;
            }

            Medicament medicament = lireFormulaire();

            if (medicament == null) return;

            medicament.setId(selectedId);

            boolean updated = service.update(medicament);

            if (updated) {
                view.afficherMessage("Médicament modifié avec succès !");
                viderFormulaire();
                chargerMedicaments();
            } else {
                view.afficherErreur("Aucune modification effectuée.");
            }

        } catch (NumberFormatException e) {
            view.afficherErreur("Veuillez saisir un prix valide.");
        } catch (Exception e) {
            view.afficherErreur("Erreur lors de la modification : " + e.getMessage());
        }
    }

    private void supprimerMedicament() {
        try {
            if (selectedId == null) {
                view.afficherErreur("Veuillez sélectionner un médicament.");
                return;
            }

            int confirmation = JOptionPane.showConfirmDialog(
                    view,
                    "Voulez-vous vraiment supprimer ce médicament ?",
                    "Confirmation",
                    JOptionPane.YES_NO_OPTION
            );

            if (confirmation == JOptionPane.YES_OPTION) {

                boolean deleted = service.deleteById(selectedId);

                if (deleted) {
                    view.afficherMessage("Médicament supprimé avec succès !");
                    viderFormulaire();
                    chargerMedicaments();
                } else {
                    view.afficherErreur("Impossible de supprimer ce médicament.");
                }
            }

        } catch (Exception e) {
            view.afficherErreur("Erreur lors de la suppression : " + e.getMessage());
        }
    }

    private Medicament lireFormulaire() {

        String nom = view.getNom();
        String fournisseur = view.getFournisseur();
        String prix = view.getPrixEstime();

        if (nom.isEmpty() || prix.isEmpty()) {
            view.afficherErreur("Le nom et le prix estimé sont obligatoires.");
            return null;
        }

        BigDecimal prixEstime = new BigDecimal(prix.replace(',', '.'));

        if (prixEstime.compareTo(BigDecimal.ZERO) < 0) {
            view.afficherErreur("Le prix ne peut pas être négatif.");
            return null;
        }

        return Medicament.builder()
                .nom(nom)
                .fournisseur(fournisseur.isEmpty() ? null : fournisseur)
                .prixEstime(prixEstime)
                .build();
    }

    private void selectionnerMedicament() {

        int row = view.getTable().getSelectedRow();

        if (row == -1) {
            selectedId = null;
            return;
        }

        selectedId = (Integer) view.getTable().getValueAt(row, 0);
        Object nomVal = view.getTable().getValueAt(row, 1);
        Object fournisseurVal = view.getTable().getValueAt(row, 2);
        Object prixVal = view.getTable().getValueAt(row, 3);

        view.remplirChamps(
                nomVal != null ? nomVal.toString() : "",
                fournisseurVal != null ? fournisseurVal.toString() : "",
                prixVal != null ? prixVal.toString() : ""
        );
    }

    private void viderFormulaire() {
        selectedId = null;
        view.viderChamps();
    }
}