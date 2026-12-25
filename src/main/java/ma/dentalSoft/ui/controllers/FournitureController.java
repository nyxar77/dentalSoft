package ma.dentalSoft.ui.controllers;

import ma.dentalSoft.domain.Fourniture;
import ma.dentalSoft.service.api.FournitureService;
import ma.dentalSoft.service.api.StockService;
import ma.dentalSoft.ui.views.StockManagementPanel;

import java.math.BigDecimal;
import java.util.function.Supplier;

public class FournitureController {

    private final StockManagementPanel view;
    private final FournitureService service;
    private final StockService stockService;
    private final Supplier<Long> currentUserId;

    private Long selectedId;

    /**
     * @param currentUserId fournit l'id de l'utilisateur connecté (session), utilisé pour tracer les mouvements
     */
    public FournitureController(
            StockManagementPanel view,
            FournitureService service,
            StockService stockService,
            Supplier<Long> currentUserId
    ) {
        this.view = view;
        this.service = service;
        this.stockService = stockService;
        this.currentUserId = currentUserId;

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

        view.getBtnEntree().addActionListener(e -> enregistrerMouvement(true));
        view.getBtnSortie().addActionListener(e -> enregistrerMouvement(false));
        view.getBtnHistorique().addActionListener(e -> afficherHistorique());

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

    // ---------- Mouvements de stock ----------

    private void enregistrerMouvement(boolean entree) {
        try {
            if (selectedId == null) {
                view.afficherErreur("Veuillez sélectionner une fourniture.");
                return;
            }
            int quantite = Integer.parseInt(view.getQuantiteMouvement());
            String motif = view.getMotif();

            if (entree) {
                stockService.enregistrerEntree(selectedId, quantite, motif, currentUserId.get());
            } else {
                stockService.enregistrerSortie(selectedId, quantite, motif, currentUserId.get());
            }

            view.afficherMessage(entree ? "Entrée enregistrée !" : "Sortie enregistrée !");
            view.viderMouvement();
            viderFormulaire();
            chargerFournitures();
        } catch (NumberFormatException e) {
            view.afficherErreur("Veuillez saisir une quantité valide (nombre entier).");
        } catch (Exception e) {
            view.afficherErreur("Erreur lors du mouvement : " + e.getMessage());
        }
    }

    private void afficherHistorique() {
        try {
            if (selectedId == null) {
                view.afficherHistorique("Historique de tous les mouvements", stockService.historique());
            } else {
                view.afficherHistorique(
                        "Historique de la fourniture " + selectedId, stockService.historique(selectedId));
            }
        } catch (Exception e) {
            view.afficherErreur("Impossible de charger l'historique : " + e.getMessage());
        }
    }

    /** Convertit le formulaire en entité ; la validation métier est faite par le service. */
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