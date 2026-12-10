package ma.dentalSoft.ui.controllers;

import ma.dentalSoft.domain.Fourniture;
import ma.dentalSoft.service.api.FournitureService;
import ma.dentalSoft.ui.views.StockManagementPanel;

import java.math.BigDecimal;

public class FournitureController {

    private final StockManagementPanel view;
    private final FournitureService service;

    private Long selectedId;

    public FournitureController(StockManagementPanel view, FournitureService service) {
        this.view = view;
        this.service = service;

        initialiserEvenements();
        chargerFournitures();
    }

    private void initialiserEvenements() {
        view.getBtnAjouter().addActionListener(e -> ajouterFourniture());
        view.getBtnModifier().addActionListener(e -> modifierFourniture());
        view.getBtnSupprimer().addActionListener(e -> supprimerFourniture());
        view.getBtnVider().addActionListener(e -> viderFormulaire());
        view.getBtnRechercher().addActionListener(e -> rechercher());
        view.getBtnToutAfficher().addActionListener(e -> chargerFournitures());

        view.getTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                selectionnerFourniture();
            }
        });
    }

    private void chargerFournitures() {
        try {
            view.afficherFournitures(service.findAll());
            view.afficherAlerte(service.findStockBas());
        } catch (Exception e) {
            view.afficherErreur("Impossible de charger les fournitures : " + e.getMessage());
        }
    }

    private void rechercher() {
        try {
            view.afficherFournitures(service.findByNomLike(view.getRecherche()));
        } catch (Exception e) {
            view.afficherErreur("Erreur lors de la recherche : " + e.getMessage());
        }
    }

    private void ajouterFourniture() {
        try {
            Fourniture fourniture = lireFormulaire();
            service.save(fourniture);

            view.afficherMessage("Fourniture ajoutée avec succès !");
            viderFormulaire();
            chargerFournitures();
        } catch (NumberFormatException e) {
            view.afficherErreur("Veuillez saisir des nombres valides (quantité, seuil, prix).");
        } catch (Exception e) {
            view.afficherErreur("Erreur lors de l'ajout : " + e.getMessage());
        }
    }

    private void modifierFourniture() {
        try {
            if (selectedId == null) {
                view.afficherErreur("Veuillez sélectionner une fourniture.");
                return;
            }
            Fourniture fourniture = lireFormulaire();
            fourniture.setId(selectedId);

            if (service.update(fourniture)) {
                view.afficherMessage("Fourniture modifiée avec succès !");
                viderFormulaire();
                chargerFournitures();
            } else {
                view.afficherErreur("Aucune modification effectuée.");
            }
        } catch (NumberFormatException e) {
            view.afficherErreur("Veuillez saisir des nombres valides (quantité, seuil, prix).");
        } catch (Exception e) {
            view.afficherErreur("Erreur lors de la modification : " + e.getMessage());
        }
    }

    private void supprimerFourniture() {
        try {
            if (selectedId == null) {
                view.afficherErreur("Veuillez sélectionner une fourniture.");
                return;
            }
            if (!view.confirmer("Voulez-vous vraiment supprimer cette fourniture ?")) {
                return;
            }
            if (service.deleteById(selectedId)) {
                view.afficherMessage("Fourniture supprimée avec succès !");
                viderFormulaire();
                chargerFournitures();
            } else {
                view.afficherErreur("Impossible de supprimer cette fourniture.");
            }
        } catch (Exception e) {
            view.afficherErreur("Erreur lors de la suppression : " + e.getMessage());
        }
    }

    private Fourniture lireFormulaire() {
        String fournisseur = view.getFournisseur();
        return Fourniture.builder()
                .nom(view.getNom())
                .categorie(view.getCategorie())
                .quantiteStock(Integer.valueOf(view.getQuantite()))
                .seuilAlerte(Integer.valueOf(view.getSeuil()))
                .fournisseur(fournisseur.isEmpty() ? null : fournisseur)
                .prixUnitaire(new BigDecimal(view.getPrix().replace(',', '.')))
                .build();
    }

    private void selectionnerFourniture() {
        int row = view.getTable().getSelectedRow();
        if (row == -1) {
            selectedId = null;
            return;
        }
        selectedId = (Long) view.getTable().getValueAt(row, 0);
        Fourniture fourniture = service.findById(selectedId);
        if (fourniture != null) {
            view.remplirChamps(fourniture);
        }
    }

    private void viderFormulaire() {
        selectedId = null;
        view.viderChamps();
    }
}