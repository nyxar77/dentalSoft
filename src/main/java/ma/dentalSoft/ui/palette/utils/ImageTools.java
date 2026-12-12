package ma.dentalSoft.ui.palette.utils;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.ImageIcon;

/** Utilitaires de chargement et de redimensionnement d'images Swing. */
public final class ImageTools {

    private ImageTools() {}

    public static ImageIcon loadIcon(String path, int w, int h) {
        var url = ImageTools.class.getResource(path);
        if (url == null) {
            throw new IllegalArgumentException("Ressource introuvable: " + path);
        }
        Image img = new ImageIcon(url).getImage().getScaledInstance(w, h, Image.SCALE_SMOOTH);
        return new ImageIcon(img);
    }

    /** Extrait une cellule d'une planche d'images puis la redimensionne. */
    public static ImageIcon loadSpriteCell(
            String path, int columns, int rows, int column, int row, int width, int height) {
        var url = ImageTools.class.getResource(path);
        if (url == null) {
            throw new IllegalArgumentException("Ressource introuvable: " + path);
        }
        var source = new ImageIcon(url).getImage();
        int sourceWidth = source.getWidth(null);
        int sourceHeight = source.getHeight(null);
        int cellWidth = sourceWidth / columns;
        int cellHeight = sourceHeight / rows;
        var sheet = new BufferedImage(sourceWidth, sourceHeight, BufferedImage.TYPE_INT_ARGB);
        var graphics = sheet.createGraphics();
        try {
            graphics.drawImage(source, 0, 0, null);
        } finally {
            graphics.dispose();
        }
        var cell = sheet.getSubimage(column * cellWidth, row * cellHeight, cellWidth, cellHeight);
        return new ImageIcon(scaleImage(cell, width, height));
    }

    public static Image scaleImage(Image source, int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source, 0, 0, width, height, null);
        } finally {
            g.dispose();
        }
        return img;
    }
}
