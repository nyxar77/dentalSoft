package ma.dentalSoft.ui.palette.charts;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import ma.dentalSoft.ui.palette.Theme;

/** Graphique circulaire (Donut) en Java2D avec légende et total central. */
public class DonutChartPanel extends JPanel {

    public record Slice(String label, double value, Color color) { }

    private final String title;
    private final String centerCaption;
    private final List<Slice> slices;

    public DonutChartPanel(String title, String centerCaption, List<Slice> slices) {
        this.title = title;
        this.centerCaption = centerCaption;
        this.slices = slices == null ? List.of() : new ArrayList<>(slices);
        setOpaque(false);
        setPreferredSize(new Dimension(380, 290));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            g2.setColor(Theme.surface());
            g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);
            g2.setColor(Theme.border());
            g2.drawRoundRect(0, 0, w - 1, h - 1, 16, 16);

            g2.setColor(Theme.text());
            g2.setFont(Theme.font(Font.BOLD, 16));
            g2.drawString(title, 20, 32);

            double total = slices.stream().mapToDouble(Slice::value).sum();
            if (slices.isEmpty() || total <= 0) {
                g2.setColor(Theme.textMuted());
                g2.setFont(Theme.font(Font.PLAIN, 13));
                g2.drawString("Aucune donnée disponible", 20, h / 2);
                return;
            }

            int diameter = Math.min(165, Math.min(h - 90, w / 2 - 20));
            int cx = 28;
            int cy = (h - diameter) / 2 + 12;

            // Background ring
            g2.setStroke(new BasicStroke(22f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            g2.setColor(Theme.surfaceAlt());
            g2.drawOval(cx + 11, cy + 11, diameter - 22, diameter - 22);

            // Slices
            double startAngle = 90.0;
            for (Slice slice : slices) {
                if (slice.value() <= 0) {
                    continue;
                }
                double sweep = -(slice.value() / total) * 360.0;
                g2.setColor(slice.color());
                g2.drawArc(
                        cx + 11,
                        cy + 11,
                        diameter - 22,
                        diameter - 22,
                        (int) Math.round(startAngle),
                        (int) Math.round(sweep));
                startAngle += sweep;
            }

            // Center total
            String totalStr = String.format("%.0f", total);
            g2.setColor(Theme.text());
            g2.setFont(Theme.font(Font.BOLD, 24));
            FontMetrics fmTotal = g2.getFontMetrics();
            int tx = cx + (diameter - fmTotal.stringWidth(totalStr)) / 2;
            int ty = cy + diameter / 2 + 4;
            g2.drawString(totalStr, tx, ty);

            g2.setColor(Theme.textMuted());
            g2.setFont(Theme.font(Font.PLAIN, 11));
            FontMetrics fmCap = g2.getFontMetrics();
            int capX = cx + (diameter - fmCap.stringWidth(centerCaption)) / 2;
            g2.drawString(centerCaption, capX, ty + 18);

            // Legend on right
            int legendX = cx + diameter + 26;
            int legendY = cy + 20;
            for (Slice slice : slices) {
                g2.setColor(slice.color());
                g2.fillRoundRect(legendX, legendY - 10, 12, 12, 4, 4);

                g2.setColor(Theme.text());
                g2.setFont(Theme.font(Font.BOLD, 13));
                g2.drawString(slice.label(), legendX + 20, legendY);

                int pct = (int) Math.round((slice.value() / total) * 100.0);
                g2.setColor(Theme.textMuted());
                g2.setFont(Theme.font(Font.PLAIN, 12));
                g2.drawString(
                        String.format("%.0f (%d%%)", slice.value(), pct),
                        legendX + 20,
                        legendY + 16);

                legendY += 42;
            }
        } finally {
            g2.dispose();
        }
    }
}
