
package ma.dentalSoft.service.export;

import ma.dentalSoft.domain.Certificat;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;

public class CertificatPdfExporter {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final Color DARK_BLUE =
            new Color(35, 55, 75);

    private static final Color TURQUOISE =
            new Color(35, 160, 155);

    private static final Color LIGHT_BLUE =
            new Color(235, 245, 250);

    private CertificatPdfExporter() {
    }

    public static void export(Certificat certificat, Path destination)
            throws DocumentException, IOException {

        if (certificat == null) {
            throw new IllegalArgumentException(
                    "Aucun certificat à exporter."
            );
        }

        if (destination == null) {
            throw new IllegalArgumentException(
                    "Le chemin du fichier PDF est obligatoire."
            );
        }

        Document document = new Document(PageSize.A4, 50, 50, 55, 50);

        try {
            PdfWriter.getInstance(
                    document,
                    new FileOutputStream(destination.toFile())
            );

            document.open();

            // Polices
            Font titleFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    22,
                    DARK_BLUE
            );

            Font subtitleFont = FontFactory.getFont(
                    FontFactory.HELVETICA,
                    11,
                    Color.GRAY
            );

            Font labelFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    11,
                    DARK_BLUE
            );

            Font valueFont = FontFactory.getFont(
                    FontFactory.HELVETICA,
                    11,
                    Color.DARK_GRAY
            );

            Font contentFont = FontFactory.getFont(
                    FontFactory.HELVETICA,
                    12,
                    Color.DARK_GRAY
            );

            // Titre
            Paragraph title = new Paragraph(
                    "CERTIFICAT MEDICAL",
                    titleFont
            );
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(8);
            document.add(title);

            Paragraph subtitle = new Paragraph(
                    "Document medical - DentalSoft",
                    subtitleFont
            );
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(30);
            document.add(subtitle);

            // Ligne décorative
            PdfPTable separator = new PdfPTable(1);
            separator.setWidthPercentage(100);
            separator.setSpacingAfter(25);

            PdfPCell separatorCell = new PdfPCell();
            separatorCell.setFixedHeight(3);
            separatorCell.setBackgroundColor(TURQUOISE);
            separatorCell.setBorder(Rectangle.NO_BORDER);

            separator.addCell(separatorCell);
            document.add(separator);

            // Informations du certificat
            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{1.2f, 2.8f});
            table.setSpacingAfter(25);

            ajouterLigne(
                    table,
                    "Numero du certificat",
                    certificat.getId() == null
                            ? "Non renseigne"
                            : certificat.getId().toString(),
                    labelFont,
                    valueFont
            );

            ajouterLigne(
                    table,
                    "Date",
                    certificat.getDate() == null
                            ? "Non renseignee"
                            : certificat.getDate().format(DATE_FORMAT),
                    labelFont,
                    valueFont
            );

            ajouterLigne(
                    table,
                    "Duree du repos",
                    certificat.getDureeRepos() == null
                            ? "Non renseignee"
                            : certificat.getDureeRepos() + " jour(s)",
                    labelFont,
                    valueFont
            );

            ajouterLigne(
                    table,
                    "ID Consultation",
                    certificat.getIdConsultation() == null
                            ? "Non renseigne"
                            : certificat.getIdConsultation().toString(),
                    labelFont,
                    valueFont
            );

            document.add(table);

            // Contenu
            Paragraph contentTitle = new Paragraph(
                    "CONTENU DU CERTIFICAT",
                    labelFont
            );
            contentTitle.setSpacingAfter(12);
            document.add(contentTitle);

            PdfPTable contentTable = new PdfPTable(1);
            contentTable.setWidthPercentage(100);

            PdfPCell contentCell = new PdfPCell(
                    new Phrase(
                            certificat.getContenu() == null
                                    ? "Aucun contenu renseigne."
                                    : certificat.getContenu(),
                            contentFont
                    )
            );

            contentCell.setPadding(15);
            contentCell.setMinimumHeight(100);
            contentCell.setBackgroundColor(LIGHT_BLUE);
            contentCell.setBorderColor(new Color(210, 225, 235));

            contentTable.addCell(contentCell);
            document.add(contentTable);

            // Pied de page
            Paragraph footer = new Paragraph(
                    "\nDocument genere par DentalSoft",
                    subtitleFont
            );
            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setSpacingBefore(35);
            document.add(footer);

        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    private static void ajouterLigne(
            PdfPTable table,
            String label,
            String value,
            Font labelFont,
            Font valueFont
    ) {
        PdfPCell labelCell = new PdfPCell(
                new Phrase(label, labelFont)
        );
        labelCell.setPadding(12);
        labelCell.setBackgroundColor(LIGHT_BLUE);
        labelCell.setBorderColor(new Color(220, 230, 235));

        PdfPCell valueCell = new PdfPCell(
                new Phrase(value, valueFont)
        );
        valueCell.setPadding(12);
        valueCell.setBorderColor(new Color(220, 230, 235));

        table.addCell(labelCell);
        table.addCell(valueCell);
    }
}
