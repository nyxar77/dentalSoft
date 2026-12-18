package ma.dentalSoft.service.export;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.domain.LigneConsultation;
import ma.dentalSoft.domain.Patient;
import ma.dentalSoft.domain.StatutFacture;
import ma.dentalSoft.dto.FactureDetailsDTO;
import ma.dentalSoft.exceptions.ServiceException;

/**
 * Générateur PDF conforme aux règles métier pour les factures DentalSoft.
 * Inclut le logo du cabinet, les coordonnées patient/consultation, le détail
 * des actes dentaires réalisés et le récapitulatif financier.
 */
public final class FacturePdfExporter {

    private static final String CLASSPATH_LOGO = "/assets/images/cabinet_dentaire.png";
    private static final Path FALLBACK_LOGO = Path.of("assets", "cabinet_dentaire.png");

    private static final Color NAVY = new Color(27, 54, 93);
    private static final Color STEEL = new Color(43, 108, 176);
    private static final Color TEXT_DARK = new Color(26, 32, 44);
    private static final Color TEXT_MUTED = new Color(90, 103, 118);
    private static final Color BORDER = new Color(216, 224, 232);
    private static final Color ROW_ALT = new Color(247, 249, 251);
    private static final Color SUCCESS = new Color(15, 118, 110);
    private static final Color WARNING = new Color(180, 83, 9);
    private static final Color DANGER = new Color(190, 18, 60);

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private FacturePdfExporter() {
    }

    /**
     * Exporte une facture enrichie au format PDF vers {@code destinationPath}.
     */
    public static Path export(FactureDetailsDTO details, Path destinationPath) {
        if (details == null || details.facture() == null) {
            throw new IllegalArgumentException("Les détails de la facture sont obligatoires pour l'export PDF");
        }
        if (destinationPath == null) {
            throw new IllegalArgumentException("Le chemin de destination du PDF est obligatoire");
        }

        Path normalized = destinationPath.toAbsolutePath().normalize();
        Path parent = normalized.getParent();
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(normalized)) {
                renderPdf(details, out);
            }
            return normalized;
        } catch (IOException | DocumentException e) {
            throw new ServiceException("Impossible de générer le PDF de la facture : " + e.getMessage(), e);
        }
    }

    private static void renderPdf(FactureDetailsDTO details, OutputStream out)
            throws DocumentException, IOException {
        Facture facture = details.facture();
        Consultation consultation = details.consultation();
        Patient patient = details.patient();
        List<LigneConsultation> lignes = details.lignes();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, NAVY);
        Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, TEXT_MUTED);
        Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, NAVY);
        Font tableHeaderFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, Color.WHITE);
        Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, TEXT_DARK);
        Font bodyBoldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, TEXT_DARK);
        Font mutedFont = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, TEXT_MUTED);

        Document document = new Document(PageSize.A4, 40, 40, 36, 36);
        PdfWriter.getInstance(document, out);
        document.open();
        try {
            // 1. En-tête : Logo + Informations Cabinet + Référence Facture
            PdfPTable header = new PdfPTable(new float[]{1.2f, 3.2f, 2.2f});
            header.setWidthPercentage(100);
            header.setSpacingAfter(16f);

            PdfPCell logoCell = new PdfPCell();
            logoCell.setBorder(Rectangle.NO_BORDER);
            logoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            Image logo = loadLogoImage();
            if (logo != null) {
                logo.scaleToFit(58, 58);
                logoCell.addElement(logo);
            }
            header.addCell(logoCell);

            PdfPCell brandCell = new PdfPCell();
            brandCell.setBorder(Rectangle.NO_BORDER);
            brandCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            brandCell.addElement(new Paragraph("Cabinet Dentaire DentalSoft", titleFont));
            brandCell.addElement(new Paragraph("Gestion clinique & financière — Rabat, Maroc", subtitleFont));
            brandCell.addElement(new Paragraph("contact@dentalsoft.ma  ·  +212 5 37 00 00 00", mutedFont));
            header.addCell(brandCell);

            PdfPCell refCell = new PdfPCell();
            refCell.setBorder(Rectangle.BOX);
            refCell.setBorderColor(BORDER);
            refCell.setBackgroundColor(ROW_ALT);
            refCell.setPadding(8f);
            refCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph pRef = new Paragraph(formatInvoiceNumber(facture), sectionFont);
            pRef.setAlignment(Element.ALIGN_RIGHT);
            refCell.addElement(pRef);
            Paragraph pDate = new Paragraph(
                    "Date : " + (facture.getDate() != null ? facture.getDate().format(DATE_FMT) : "—"),
                    bodyFont);
            pDate.setAlignment(Element.ALIGN_RIGHT);
            refCell.addElement(pDate);
            Paragraph pStatut = new Paragraph(
                    "Statut : " + statutLabel(facture.getStatut()),
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, statutColor(facture.getStatut())));
            pStatut.setAlignment(Element.ALIGN_RIGHT);
            refCell.addElement(pStatut);
            header.addCell(refCell);

            document.add(header);

            // Séparateur horizontal
            PdfPTable divider = new PdfPTable(1);
            divider.setWidthPercentage(100);
            divider.setSpacingAfter(14f);
            PdfPCell divCell = new PdfPCell();
            divCell.setFixedHeight(2f);
            divCell.setBackgroundColor(NAVY);
            divCell.setBorder(Rectangle.NO_BORDER);
            divider.addCell(divCell);
            document.add(divider);

            // 2. Cartes Patient & Consultation
            PdfPTable infoGrid = new PdfPTable(new float[]{1f, 1f});
            infoGrid.setWidthPercentage(100);
            infoGrid.setSpacingAfter(16f);

            PdfPCell patientBox = createInfoBox("PATIENT");
            if (patient != null) {
                String fullName = safeText(patient.getPrenom()) + " " + safeText(patient.getNom());
                patientBox.addElement(new Paragraph(fullName.trim(), bodyBoldFont));
                if (patient.getTel() != null && !patient.getTel().isBlank()) {
                    patientBox.addElement(new Paragraph("Téléphone : " + patient.getTel(), bodyFont));
                }
                if (patient.getEmail() != null && !patient.getEmail().isBlank()) {
                    patientBox.addElement(new Paragraph("Email : " + patient.getEmail(), bodyFont));
                }
            } else {
                patientBox.addElement(new Paragraph("Patient rattaché à la consultation #"
                        + facture.getIdConsultation(), bodyFont));
            }
            infoGrid.addCell(patientBox);

            PdfPCell consultBox = createInfoBox("CONSULTATION ASSOCIÉE");
            consultBox.addElement(new Paragraph("Consultation N° #" + facture.getIdConsultation(), bodyBoldFont));
            if (consultation != null) {
                if (consultation.getDateConsultation() != null) {
                    consultBox.addElement(new Paragraph(
                            "Date soin : " + consultation.getDateConsultation().format(DATE_TIME_FMT),
                            bodyFont));
                }
                if (consultation.getStatut() != null) {
                    consultBox.addElement(new Paragraph(
                            "État clinique : " + consultation.getStatut().name(),
                            bodyFont));
                }
            }
            infoGrid.addCell(consultBox);
            document.add(infoGrid);

            // 3. Tableau détaillé des actes
            Paragraph actsTitle = new Paragraph("Détail des actes dentaires facturés", sectionFont);
            actsTitle.setSpacingAfter(6f);
            document.add(actsTitle);

            PdfPTable itemsTable = new PdfPTable(new float[]{1.1f, 2.8f, 0.9f, 0.7f, 1.25f, 1.25f});
            itemsTable.setWidthPercentage(100);
            itemsTable.setSpacingAfter(16f);

            addHeaderCell(itemsTable, "Code", tableHeaderFont, Element.ALIGN_LEFT);
            addHeaderCell(itemsTable, "Acte / Prestation", tableHeaderFont, Element.ALIGN_LEFT);
            addHeaderCell(itemsTable, "Dent", tableHeaderFont, Element.ALIGN_CENTER);
            addHeaderCell(itemsTable, "Qté", tableHeaderFont, Element.ALIGN_CENTER);
            addHeaderCell(itemsTable, "Prix unit.", tableHeaderFont, Element.ALIGN_RIGHT);
            addHeaderCell(itemsTable, "Sous-total", tableHeaderFont, Element.ALIGN_RIGHT);

            if (lignes.isEmpty()) {
                addBodyCell(itemsTable, "SOIN", bodyFont, Element.ALIGN_LEFT, Color.WHITE);
                addBodyCell(itemsTable, "Forfait soins dentaires (Consultation #" + facture.getIdConsultation() + ")",
                        bodyFont, Element.ALIGN_LEFT, Color.WHITE);
                addBodyCell(itemsTable, "—", bodyFont, Element.ALIGN_CENTER, Color.WHITE);
                addBodyCell(itemsTable, "1", bodyFont, Element.ALIGN_CENTER, Color.WHITE);
                addBodyCell(itemsTable, formatMoney(facture.getMontantTotal()), bodyFont, Element.ALIGN_RIGHT, Color.WHITE);
                addBodyCell(itemsTable, formatMoney(facture.getMontantTotal()), bodyBoldFont, Element.ALIGN_RIGHT, Color.WHITE);
            } else {
                for (int i = 0; i < lignes.size(); i++) {
                    LigneConsultation ligne = lignes.get(i);
                    Color rowBg = i % 2 == 1 ? ROW_ALT : Color.WHITE;
                    String code = ligne.getActe() != null && ligne.getActe().getCode() != null
                            ? ligne.getActe().getCode()
                            : "ACTE-" + ligne.getIdActe();
                    String libelle = ligne.getActe() != null && ligne.getActe().getLibelle() != null
                            ? ligne.getActe().getLibelle()
                            : "Acte dentaire #" + ligne.getIdActe();
                    String dent = ligne.getNumDent() != null ? "FDI " + ligne.getNumDent() : "—";
                    int qty = ligne.getQuantite() == null || ligne.getQuantite() < 1 ? 1 : ligne.getQuantite();

                    addBodyCell(itemsTable, code, bodyFont, Element.ALIGN_LEFT, rowBg);
                    addBodyCell(itemsTable, libelle, bodyFont, Element.ALIGN_LEFT, rowBg);
                    addBodyCell(itemsTable, dent, bodyFont, Element.ALIGN_CENTER, rowBg);
                    addBodyCell(itemsTable, String.valueOf(qty), bodyFont, Element.ALIGN_CENTER, rowBg);
                    addBodyCell(itemsTable, formatMoney(ligne.getPrixPatient()), bodyFont, Element.ALIGN_RIGHT, rowBg);
                    addBodyCell(itemsTable, formatMoney(ligne.getMontantLigne()), bodyBoldFont, Element.ALIGN_RIGHT, rowBg);
                }
            }
            document.add(itemsTable);

            // 4. Récapitulatif financier (aligné à droite)
            PdfPTable summaryWrap = new PdfPTable(new float[]{1.3f, 1.2f});
            summaryWrap.setWidthPercentage(100);
            summaryWrap.setSpacingAfter(22f);

            PdfPCell noteCell = new PdfPCell();
            noteCell.setBorder(Rectangle.NO_BORDER);
            noteCell.setPaddingRight(14f);
            noteCell.addElement(new Paragraph("Observations & Règlement", sectionFont));
            noteCell.addElement(new Paragraph(
                    "Facture générée par DentalSoft (Module Facturation, Paiements & Caisse). "
                            + "Tout versement partiel ou total est mis à jour en temps réel dans le suivi de caisse.",
                    mutedFont));
            summaryWrap.addCell(noteCell);

            PdfPTable totals = new PdfPTable(new float[]{1.35f, 1.15f});
            totals.setWidthPercentage(100);
            addTotalRow(totals, "Montant total", formatMoney(facture.getMontantTotal()), bodyBoldFont, ROW_ALT);
            addTotalRow(totals, "Montant payé", formatMoney(facture.getMontantPaye()),
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, SUCCESS), Color.WHITE);
            addTotalRow(totals, "Reste à payer", formatMoney(facture.getResteAPayer()),
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10f,
                            facture.getResteAPayer().compareTo(BigDecimal.ZERO) > 0 ? DANGER : SUCCESS),
                    ROW_ALT);
            addTotalRow(totals, "Statut", statutLabel(facture.getStatut()),
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, statutColor(facture.getStatut())),
                    Color.WHITE);

            PdfPCell totalsCell = new PdfPCell(totals);
            totalsCell.setBorder(Rectangle.BOX);
            totalsCell.setBorderColor(STEEL);
            totalsCell.setPadding(0f);
            summaryWrap.addCell(totalsCell);
            document.add(summaryWrap);

            // 5. Pied de page
            Paragraph footer = new Paragraph(
                    "Document édité le " + LocalDateTime.now().format(DATE_TIME_FMT)
                            + "  ·  DentalSoft v1.0 — Cabinet Dentaire",
                    mutedFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);
        } finally {
            document.close();
        }
    }

    private static Image loadLogoImage() {
        try (InputStream stream = FacturePdfExporter.class.getResourceAsStream(CLASSPATH_LOGO)) {
            if (stream != null) {
                return Image.getInstance(stream.readAllBytes());
            }
        } catch (Exception ignored) {
            // Fallback sur fichier local si disponible.
        }
        try {
            if (Files.isRegularFile(FALLBACK_LOGO)) {
                return Image.getInstance(Files.readAllBytes(FALLBACK_LOGO));
            }
        } catch (Exception ignored) {
            // Le PDF reste générable même sans image.
        }
        return null;
    }

    private static PdfPCell createInfoBox(String title) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.BOX);
        cell.setBorderColor(BORDER);
        cell.setBackgroundColor(ROW_ALT);
        cell.setPadding(9f);
        Font f = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, STEEL);
        Paragraph heading = new Paragraph(title, f);
        heading.setSpacingAfter(4f);
        cell.addElement(heading);
        return cell;
    }

    private static void addHeaderCell(PdfPTable table, String label, Font font, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(label, font));
        cell.setBackgroundColor(NAVY);
        cell.setBorderColor(NAVY);
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(7f);
        table.addCell(cell);
    }

    private static void addBodyCell(PdfPTable table, String text, Font font, int align, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setBorderColor(BORDER);
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(6f);
        table.addCell(cell);
    }

    private static void addTotalRow(PdfPTable table, String label, String value, Font valueFont, Color bg) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label, FontFactory.getFont(FontFactory.HELVETICA, 9.5f, TEXT_MUTED)));
        labelCell.setBackgroundColor(bg);
        labelCell.setBorderColor(BORDER);
        labelCell.setPadding(6.5f);
        table.addCell(labelCell);

        PdfPCell valCell = new PdfPCell(new Phrase(value, valueFont));
        valCell.setBackgroundColor(bg);
        valCell.setBorderColor(BORDER);
        valCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        valCell.setPadding(6.5f);
        table.addCell(valCell);
    }

    public static String formatInvoiceNumber(Facture facture) {
        int year = facture.getDate() != null ? facture.getDate().getYear() : LocalDate.now().getYear();
        long id = facture.getId() != null ? facture.getId() : 0L;
        return String.format("FAC-%d-%04d", year, id);
    }

    private static String formatMoney(BigDecimal amount) {
        BigDecimal safe = amount == null ? BigDecimal.ZERO : amount;
        return safe.setScale(2, RoundingMode.HALF_UP).toPlainString() + " MAD";
    }

    private static String statutLabel(StatutFacture statut) {
        if (statut == null) {
            return "NON PAYÉE";
        }
        return switch (statut) {
            case PAYEE -> "PAYÉE";
            case PARTIELLE -> "PARTIELLE";
            case NON_PAYEE -> "NON PAYÉE";
        };
    }

    private static Color statutColor(StatutFacture statut) {
        if (statut == null) {
            return DANGER;
        }
        return switch (statut) {
            case PAYEE -> SUCCESS;
            case PARTIELLE -> WARNING;
            case NON_PAYEE -> DANGER;
        };
    }

    private static String safeText(String value) {
        return value == null ? "" : value;
    }
}
