
package ma.dentalSoft.ui.controllers;

import ma.dentalSoft.domain.Certificat;
import ma.dentalSoft.service.api.CertificatService;
import ma.dentalSoft.service.export.CertificatPdfExporter;
import ma.dentalSoft.ui.views.CertificatView;

import javax.swing.*;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public class CertificatController {

    private final CertificatView view;
    private final CertificatService service;

    private Integer selectedId;

    public CertificatController(
            CertificatView view,
            CertificatService service
    ) {
        this.view = view;
        this.service = service;

        initialiserEvenements();
        chargerCertificats();
    }

    private void initialiserEvenements() {

        view.getBtnAjouter().addActionListener(e -> ajouterCertificat());
        view.getBtnModifier().addActionListener(e -> modifierCertificat());
        view.getBtnSupprimer().addActionListener(e -> supprimerCertificat());
        view.getBtnVider().addActionListener(e -> viderFormulaire());
        view.getBtnExporterPdf().addActionListener(e -> exporterCertificatPdf());

        view.getTableCertificats().getSelectionModel()
                .addListSelectionListener(e -> {
                    if (!e.getValueIsAdjusting()) {
                        selectionnerCertificat();
                    }
                });
    }

    private void chargerCertificats() {
        try {
            List<Certificat> certificats = service.findAll();
            view.afficherCertificats(certificats);
        } catch (Exception e) {
            view.afficherErreur(
                    "Impossible de charger les certificats : " + e.getMessage()
            );
        }
    }

    private Certificat lireFormulaire() {

        try {
            String date = view.getTxtDate().getText().trim();
            String contenu = view.getTxtContenu().getText().trim();
            String duree = view.getTxtDureeRepos().getText().trim();
            String idConsultation =
                    view.getTxtIdConsultation().getText().trim();

            if (date.isEmpty() || contenu.isEmpty()
                    || duree.isEmpty() || idConsultation.isEmpty()) {
                view.afficherErreur("Veuillez remplir tous les champs.");
                return null;
            }

            int jours = Integer.parseInt(duree);
            int consultation = Integer.parseInt(idConsultation);

            if (jours < 0) {
                view.afficherErreur(
                        "La durée du repos ne peut pas être négative."
                );
                return null;
            }

            return Certificat.builder()
                    .date(LocalDate.parse(date))
                    .contenu(contenu)
                    .dureeRepos(jours)
                    .idConsultation(consultation)
                    .build();

        } catch (NumberFormatException e) {
            view.afficherErreur(
                    "La durée et l'ID consultation doivent être numériques."
            );
        } catch (Exception e) {
            view.afficherErreur(
                    "Date invalide. Format attendu : AAAA-MM-JJ."
            );
        }

        return null;
    }

    private void ajouterCertificat() {
        try {
            Certificat certificat = lireFormulaire();
            if (certificat == null) return;

            service.save(certificat);

            view.afficherMessage("Certificat ajouté avec succès !");
            viderFormulaire();
            chargerCertificats();

        } catch (Exception e) {
            view.afficherErreur(
                    "Erreur lors de l'ajout : " + e.getMessage()
            );
        }
    }

    private void modifierCertificat() {
        try {
            if (selectedId == null) {
                view.afficherErreur("Veuillez sélectionner un certificat.");
                return;
            }

            Certificat certificat = lireFormulaire();
            if (certificat == null) return;

            certificat.setId(selectedId);

            if (service.update(certificat)) {
                view.afficherMessage("Certificat modifié avec succès !");
                viderFormulaire();
                chargerCertificats();
            } else {
                view.afficherErreur("Aucune modification effectuée.");
            }

        } catch (Exception e) {
            view.afficherErreur(
                    "Erreur lors de la modification : " + e.getMessage()
            );
        }
    }

    private void supprimerCertificat() {
        try {
            if (selectedId == null) {
                view.afficherErreur("Veuillez sélectionner un certificat.");
                return;
            }

            int confirmation = JOptionPane.showConfirmDialog(
                    view,
                    "Voulez-vous vraiment supprimer ce certificat ?",
                    "Confirmation",
                    JOptionPane.YES_NO_OPTION
            );

            if (confirmation == JOptionPane.YES_OPTION) {
                if (service.deleteById(selectedId)) {
                    view.afficherMessage("Certificat supprimé avec succès !");
                    viderFormulaire();
                    chargerCertificats();
                } else {
                    view.afficherErreur(
                            "Impossible de supprimer le certificat."
                    );
                }
            }

        } catch (Exception e) {
            view.afficherErreur(
                    "Erreur lors de la suppression : " + e.getMessage()
            );
        }
    }

    private void exporterCertificatPdf() {

        try {
            if (selectedId == null) {
                view.afficherErreur(
                        "Veuillez sélectionner un certificat à exporter."
                );
                return;
            }

            Certificat certificat = service.findById(selectedId);

            if (certificat == null) {
                view.afficherErreur(
                        "Le certificat sélectionné est introuvable."
                );
                return;
            }

            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Enregistrer le certificat PDF");
            fileChooser.setSelectedFile(
                    new File("Certificat_" + selectedId + ".pdf")
            );

            int resultat = fileChooser.showSaveDialog(view);

            if (resultat != JFileChooser.APPROVE_OPTION) {
                return;
            }

            File fichier = fileChooser.getSelectedFile();

            String chemin = fichier.getAbsolutePath();

            if (!chemin.toLowerCase().endsWith(".pdf")) {
                fichier = new File(chemin + ".pdf");
            }

            CertificatPdfExporter.export(
                    certificat,
                    fichier.toPath()
            );

            view.afficherMessage(
                    "Certificat PDF exporté avec succès !\n"
                            + fichier.getAbsolutePath()
            );

        } catch (Exception e) {
            view.afficherErreur(
                    "Erreur lors de l'exportation PDF : " + e.getMessage()
            );
        }
    }

    private void selectionnerCertificat() {

        int row = view.getTableCertificats().getSelectedRow();

        if (row == -1) {
            selectedId = null;
            return;
        }

        selectedId = (Integer) view.getTableCertificats().getValueAt(row, 0);

        Certificat certificat = service.findById(selectedId);

        if (certificat != null) {
            view.remplirChamps(certificat);
        }
    }

    private void viderFormulaire() {
        selectedId = null;
        view.viderChamps();
    }
}
