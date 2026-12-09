package ma.dentalSoft.ui.palette.charts;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import ma.dentalSoft.ui.palette.Theme;

/** Graphique à barres arrondies en Java2D compatible mode Clair & Sombre. */
public class BarChartPanel extends JPanel {

    public record Entry(String label, double value) { }

    private final String title;
    private final String unit;
    private final List<Entry> entries;

    public BarChartPanel(String title, String unit, List<Entry> entries) {
        this.title = title;
        this.unit = unit == null ? "" : unit;
        this.entries = entries == null ? List.of() : new ArrayList<>(entries);
        setOpaque(false);
        setPreferredSize(new Dimension(480, 290));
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

            // Card background
            g2.setColor(Theme.surface());
            g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);
            g2.setColor(Theme.border());
            g2.drawRoundRect(0, 0, w - 1, h - 1, 16, 16);

            // Title
            g2.setColor(Theme.text());
            g2.setFont(Theme.font(Font.BOLD, 16));
            g2.drawString(title, 20, 32);

            if (entries.isEmpty()) {
                g2.setColor(Theme.textMuted());
                g2.setFont(Theme.font(Font.PLAIN, 13));
                g2.drawString("Aucune donnée disponible", 20, h / 2);
                return;
            }

            int padLeft = 52;
            int padRight = 22;
            int padTop = 54;
            int padBottom = 48;
            int plotW = Math.max(10, w - padLeft - padRight);
            int plotH = Math.max(10, h - padTop - padBottom);

            double maxVal = entries.stream().mapToDouble(Entry::value).max().orElse(1.0);
            if (maxVal <= 0) {
                maxVal = 1.0;
            }

            // Horizontal gridlines
            int gridSteps = 4;
            g2.setFont(Theme.font(Font.PLAIN, 11));
            for (int i = 0; i <= gridSteps; i++) {
                int y = padTop + plotH - (i * plotH / gridSteps);
                g2.setColor(Theme.border());
                g2.drawLine(padLeft, y, padLeft + plotW, y);

                double tick = (maxVal * i) / gridSteps;
                String tickLabel = String.format("%.0f", tick);
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(Theme.textMuted());
                g2.drawString(tickLabel, padLeft - fm.stringWidth(tickLabel) - 8, y + 4);
            }

            // Bars
            int count = entries.size();
            int slotW = plotW / count;
            int barW = Math.min(44, Math.max(16, (int) (slotW * 0.56)));

            for (int i = 0; i < count; i++) {
                Entry entry = entries.get(i);
                int barH = (int) Math.round((entry.value() / maxVal) * plotH);
                int x = padLeft + i * slotW + (slotW - barW) / 2;
                int y = padTop + plotH - barH;

                Color topColor = (i % 2 == 0) ? Theme.accent() : Theme.primary();
                Color bottomColor = (i % 2 == 0) ? Theme.primary() : Theme.primaryHover();
                g2.setPaint(new GradientPaint(x, y, topColor, x, padTop + plotH, bottomColor));
                g2.fillRoundRect(x, y, barW, Math.max(4, barH), 10, 10);

                // Value above bar
                String valText = String.format("%.0f%s", entry.value(), unit.isEmpty() ? "" : " " + unit);
                g2.setColor(Theme.text());
                g2.setFont(Theme.font(Font.BOLD, 11));
                FontMetrics valFm = g2.getFontMetrics();
                int vx = x + (barW - valFm.stringWidth(valText)) / 2;
                g2.drawString(valText, vx, Math.max(padTop - 4, y - 6));

                // Truncated label below bar
                String lbl = truncate(entry.label(), 11);
                g2.setColor(Theme.textMuted());
                g2.setFont(Theme.font(Font.PLAIN, 11));
                FontMetrics lblFm = g2.getFontMetrics();
                int lx = x + (barW - lblFm.stringWidth(lbl)) / 2;
                g2.drawString(lbl, lx, padTop + plotH + 20);
            }
        } finally {
            g2.dispose();
        }
    }

    private static String truncate(String text, int maxLen) {
        if (text == null) {
            return "";
        }
        return text.length() <= maxLen ? text : text.substring(0, maxLen - 1) + "…";
    }
}
