
package ma.dentalSoft.service.export;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import ma.dentalSoft.domain.Ordonnance;
import ma.dentalSoft.domain.Prescription;
import ma.dentalSoft.domain.Medicament;
import ma.dentalSoft.exceptions.ServiceException;

public final class OrdonnancePdfExporter {

    private static final Color NAVY = new Color(27, 54, 93);
    private static final Color STEEL = new Color(43, 108, 176);
    private static final Color TEXT = new Color(26, 32, 44);
    private static final Color MUTED = new Color(90, 103, 118);
    private static final Color BORDER = new Color(216, 224, 232);
    private static final Color ROW_ALT = new Color(247, 249, 251);

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private OrdonnancePdfExporter() {
    }

    public static Path export(
            Ordonnance ordonnance,
            List<Prescription> prescriptions,
            List<Medicament> medicaments,
            Path destinationPath) {

        if (ordonnance == null) {
            throw new IllegalArgumentException("L'ordonnance est obligatoire");
        }

        if (destinationPath == null) {
            throw new IllegalArgumentException("Le chemin de destination est obligatoire");
        }

        Path normalized = destinationPath.toAbsolutePath().normalize();

        try {
            if (normalized.getParent() != null) {
                Files.createDirectories(normalized.getParent());
            }

            try (OutputStream out = Files.newOutputStream(normalized)) {
                renderPdf(ordonnance, prescriptions, medicaments, out);
            }

            return normalized;

        } catch (IOException | DocumentException e) {
            throw new ServiceException(
                    "Impossible de générer le PDF de l'ordonnance : " + e.getMessage(), e);
        }
    }

    private static void renderPdf(
            Ordonnance ordonnance,
            List<Prescription> prescriptions,
            List<Medicament> medicaments,
            OutputStream out) throws DocumentException, IOException {

        Font titleFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD, 19, NAVY);

        Font sectionFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD, 11, NAVY);

        Font bodyFont = FontFactory.getFont(
                FontFactory.HELVETICA, 10, TEXT);

        Font mutedFont = FontFactory.getFont(
                FontFactory.HELVETICA, 9, MUTED);

        Font headerFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD, 9, Color.WHITE);

        Document document = new Document(PageSize.A4, 45, 45, 45, 45);

        PdfWriter.getInstance(document, out);
        document.open();

        try {
            Paragraph title = new Paragraph(
                    "CABINET DENTAIRE DENTALSOFT", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(5);
            document.add(title);

            Paragraph subtitle = new Paragraph(
                    "ORDONNANCE MÉDICALE", sectionFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(25);
            document.add(subtitle);

            PdfPTable info = new PdfPTable(2);
            info.setWidthPercentage(100);
            info.setSpacingAfter(20);

            addInfoCell(info, "Numéro : #" + ordonnance.getId(), bodyFont);
            addInfoCell(info, "Consultation : #" + ordonnance.getIdConsultation(), bodyFont);

            String date = ordonnance.getDate() != null
                    ? ordonnance.getDate().format(DATE_FMT)
                    : "—";

            addInfoCell(info, "Date : " + date, bodyFont);
            addInfoCell(info, "Établissement : DentalSoft", bodyFont);

            document.add(info);

            Paragraph prescriptionsTitle =
                    new Paragraph("Médicaments prescrits", sectionFont);
            prescriptionsTitle.setSpacingAfter(10);
            document.add(prescriptionsTitle);

            PdfPTable table = new PdfPTable(new float[]{0.8f, 2.5f, 3.2f});
            table.setWidthPercentage(100);

            addHeader(table, "N°", headerFont);
            addHeader(table, "Médicament", headerFont);
            addHeader(table, "Posologie", headerFont);

            Map<Integer, Medicament> medicamentMap =
                    (medicaments == null ? List.<Medicament>of() : medicaments)
                            .stream()
                            .filter(m -> m.getId() != null)
                            .collect(Collectors.toMap(
                                    Medicament::getId,
                                    Function.identity(),
                                    (a, b) -> a
                            ));

            List<Prescription> liste = prescriptions == null
                    ? List.of()
                    : prescriptions.stream()
                    .filter(p -> ordonnance.getId().equals(p.getIdOrdonnance()))
                    .toList();

            if (liste.isEmpty()) {
                PdfPCell empty = new PdfPCell(
                        new com.lowagie.text.Phrase(
                                "Aucune prescription associée.", bodyFont));
                empty.setColspan(3);
                empty.setPadding(10);
                table.addCell(empty);
            } else {
                for (int i = 0; i < liste.size(); i++) {
                    Prescription p = liste.get(i);

                    Medicament medicament =
                            medicamentMap.get(p.getIdMedicament());

                    Color bg = i % 2 == 0 ? Color.WHITE : ROW_ALT;

                    addBody(table, String.valueOf(i + 1), bodyFont, bg);
                    addBody(table,
                            medicament != null && medicament.getNom() != null
                                    ? medicament.getNom()
                                    : "Médicament #" + p.getIdMedicament(),
                            bodyFont, bg);
                    addBody(table,
                            p.getPosologie() != null ? p.getPosologie() : "—",
                            bodyFont, bg);
                }
            }

            document.add(table);

            Paragraph footer = new Paragraph(
                    "\nDocument généré par DentalSoft — "
                            + LocalDate.now().format(DATE_FMT),
                    mutedFont);

            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setSpacingBefore(35);
            document.add(footer);

        } finally {
            document.close();
        }
    }

    private static void addInfoCell(
            PdfPTable table, String text, Font font) {

        PdfPCell cell = new PdfPCell(
                new com.lowagie.text.Phrase(text, font));

        cell.setBorderColor(BORDER);
        cell.setPadding(10);
        cell.setBackgroundColor(ROW_ALT);
        table.addCell(cell);
    }

    private static void addHeader(
            PdfPTable table, String text, Font font) {

        PdfPCell cell = new PdfPCell(
                new com.lowagie.text.Phrase(text, font));

        cell.setBackgroundColor(NAVY);
        cell.setBorderColor(NAVY);
        cell.setPadding(9);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(cell);
    }

    private static void addBody(
            PdfPTable table, String text, Font font, Color bg) {

        PdfPCell cell = new PdfPCell(
                new com.lowagie.text.Phrase(text, font));

        cell.setBackgroundColor(bg);
        cell.setBorderColor(BORDER);
        cell.setPadding(9);
        table.addCell(cell);
    }
}
