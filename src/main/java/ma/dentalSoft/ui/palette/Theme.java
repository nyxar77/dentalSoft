package ma.dentalSoft.ui.palette;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.prefs.Preferences;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.ui.palette.components.ModernButton;
import ma.dentalSoft.ui.palette.fields.CustomPasswordField;
import ma.dentalSoft.ui.palette.fields.CustomTextField;
import ma.dentalSoft.ui.palette.icons.ToothLogoIcon;
import ma.dentalSoft.ui.palette.utils.ImageTools;

/** Design system moderne Light / Dark commun à toutes les vues Swing de DentalSoft. */
public final class Theme {

    public enum Mode {
        LIGHT,
        DARK
    }

    private static final String THEME_PREF_KEY = "dentalsoft.themeMode";
    private static final Preferences PREFERENCES = Preferences.userNodeForPackage(Theme.class);
    private static volatile Mode currentMode = loadSavedMode();
    private static volatile String preferredFontFamily = "Inter";

    // Light palette
    private static final Color L_PRIMARY = new Color(15, 76, 129);
    private static final Color L_PRIMARY_HOVER = new Color(22, 96, 163);
    private static final Color L_ACCENT = new Color(13, 148, 136);
    private static final Color L_ACCENT_SOFT = new Color(224, 247, 244);
    private static final Color L_BG = new Color(243, 246, 250);
    private static final Color L_SURFACE = Color.WHITE;
    private static final Color L_SURFACE_ALT = new Color(248, 250, 252);
    private static final Color L_TEXT = new Color(15, 23, 42);
    private static final Color L_TEXT_MUTED = new Color(100, 116, 139);
    private static final Color L_FIELD_BG = new Color(248, 250, 252);
    private static final Color L_BORDER = new Color(226, 232, 240);
    private static final Color L_SIDEBAR = new Color(11, 37, 69);
    private static final Color L_SIDEBAR_HOVER = new Color(22, 58, 99);
    private static final Color L_SIDEBAR_TEXT = Color.WHITE;
    private static final Color L_SIDEBAR_MUTED = new Color(165, 196, 224);

    // Dark palette
    private static final Color D_PRIMARY = new Color(56, 189, 248);
    private static final Color D_PRIMARY_HOVER = new Color(14, 165, 233);
    private static final Color D_ACCENT = new Color(45, 212, 191);
    private static final Color D_ACCENT_SOFT = new Color(19, 58, 62);
    private static final Color D_BG = new Color(11, 17, 32);
    private static final Color D_SURFACE = new Color(19, 28, 49);
    private static final Color D_SURFACE_ALT = new Color(27, 38, 63);
    private static final Color D_TEXT = new Color(241, 245, 249);
    private static final Color D_TEXT_MUTED = new Color(148, 163, 184);
    private static final Color D_FIELD_BG = new Color(15, 23, 42);
    private static final Color D_BORDER = new Color(42, 57, 84);
    private static final Color D_SIDEBAR = new Color(7, 12, 24);
    private static final Color D_SIDEBAR_HOVER = new Color(21, 34, 56);
    private static final Color D_SIDEBAR_TEXT = new Color(248, 250, 252);
    private static final Color D_SIDEBAR_MUTED = new Color(148, 163, 184);

    // Semantic colors
    public static final Color ERROR = new Color(220, 38, 38);
    public static final Color SUCCESS = new Color(16, 185, 129);
    public static final Color WARNING = new Color(245, 158, 11);

    public static final int SPACE_XS = 6;
    public static final int SPACE_SM = 12;
    public static final int SPACE_MD = 20;
    public static final int SPACE_LG = 28;
    public static final int FIELD_HEIGHT = 46;

    private static final String LUCIDE_ICON_ROOT = "/assets/icons/lucide/";
    private static final String AUTH_IMAGE_ROOT = "/assets/images/auth";
    private static final String AVATAR_SHEET = "/assets/images/avatars/role-avatars.png";

    /** Symboles communs aux boutons, titres et zones de navigation. */
    public enum Symbol {
        LOGO("sparkles"), PATIENT("user-round"), ADD("plus"), EDIT("pencil"),
        DELETE("trash"), DETAILS("eye"), DOSSIER("folder-open"),
        ANTECEDENT("activity"), SEARCH("search"), REFRESH("refresh-cw"),
        BACK("arrow-left"), NEXT("chevron-right"), PREVIOUS("chevron-left"),
        ABOUT("info"), SETTINGS("settings"), LOGOUT("log-out"),
        DATABASE("database"), CLOCK("clock"), SAVE("save"), CANCEL_ACTION("x"),
        HOME("building"), ID_CARD("id-card"), CALENDAR("calendar-days"),
        PHONE("phone"), EMAIL("mail"), ADDRESS("map-pin"),
        WORK("briefcase-business"), BLOOD("droplet"), INSURANCE("shield-check"),
        EMERGENCY("triangle-exclamation-point"), USERS("users"),
        APPOINTMENT("calendar-clock"), CONSULTATION("stethoscope"),
        PRESCRIPTION("pill"), CERTIFICATE("file-badge"), FINANCE("wallet-cards"),
        PROFILE("circle-user-round"), PASSWORD("lock-keyhole"),
        LOGIN("log-in"), CANCEL_CIRCLE("circle-x"), MINIMIZE("minus"),
        MAXIMIZE("maximize"), RESTORE("minimize"), EXIT("power"),
        CHEVRON_DOWN("chevron-down");

        private final String resourceName;

        Symbol(String resourceName) {
            this.resourceName = resourceName;
        }
    }

    public enum Icon {
        USER(Symbol.PATIENT), LOCK(Symbol.PASSWORD),
        SIGN_IN(Symbol.LOGIN), CANCEL(Symbol.CANCEL_CIRCLE);

        private final Symbol symbol;

        Icon(Symbol symbol) {
            this.symbol = symbol;
        }
    }

    private static final Map<LucideIconKey, ImageIcon> LUCIDE_ICON_CACHE = new ConcurrentHashMap<>();
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    private Theme() {}

    public static Mode getMode() {
        return currentMode;
    }

    public static boolean isDark() {
        return currentMode == Mode.DARK;
    }

    public static void setMode(Mode mode) {
        if (mode == null) {
            return;
        }
        currentMode = mode;
        PREFERENCES.put(THEME_PREF_KEY, mode.name());
        try {
            PREFERENCES.flush();
        } catch (Exception ignored) {
            // Best-effort persistence
        }
        install();
    }

    public static Mode toggleMode() {
        Mode next = isDark() ? Mode.LIGHT : Mode.DARK;
        setMode(next);
        return next;
    }

    private static Mode loadSavedMode() {
        String saved = PREFERENCES.get(THEME_PREF_KEY, Mode.LIGHT.name());
        return Mode.DARK.name().equalsIgnoreCase(saved) ? Mode.DARK : Mode.LIGHT;
    }

    public static Color primary() { return isDark() ? D_PRIMARY : L_PRIMARY; }
    public static Color primaryHover() { return isDark() ? D_PRIMARY_HOVER : L_PRIMARY_HOVER; }
    public static Color primaryText() { return isDark() ? new Color(7, 12, 24) : Color.WHITE; }
    public static Color accent() { return isDark() ? D_ACCENT : L_ACCENT; }
    public static Color accentSoft() { return isDark() ? D_ACCENT_SOFT : L_ACCENT_SOFT; }
    public static Color background() { return isDark() ? D_BG : L_BG; }
    public static Color surface() { return isDark() ? D_SURFACE : L_SURFACE; }
    public static Color surfaceAlt() { return isDark() ? D_SURFACE_ALT : L_SURFACE_ALT; }
    public static Color text() { return isDark() ? D_TEXT : L_TEXT; }
    public static Color textMuted() { return isDark() ? D_TEXT_MUTED : L_TEXT_MUTED; }
    public static Color fieldBackground() { return isDark() ? D_FIELD_BG : L_FIELD_BG; }
    public static Color border() { return isDark() ? D_BORDER : L_BORDER; }
    public static Color sidebar() { return isDark() ? D_SIDEBAR : L_SIDEBAR; }
    public static Color sidebarHover() { return isDark() ? D_SIDEBAR_HOVER : L_SIDEBAR_HOVER; }
    public static Color sidebarText() { return isDark() ? D_SIDEBAR_TEXT : L_SIDEBAR_TEXT; }
    public static Color sidebarTextMuted() { return isDark() ? D_SIDEBAR_MUTED : L_SIDEBAR_MUTED; }

    public static void install() {
        try {
            if (isDark()) {
                FlatDarkLaf.setup();
            } else {
                FlatLightLaf.setup();
            }
        } catch (Exception ignored) {
            // Fallback to default LAF if headless/unavailable
        }

        UIManager.put("Component.arc", 12);
        UIManager.put("Button.arc", 12);
        UIManager.put("TextComponent.arc", 12);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.focusColor", accent());
        UIManager.put("Component.borderColor", border());
        UIManager.put("Component.focusedBorderColor", accent());
        UIManager.put("Component.disabledBorderColor", border());

        UIManager.put("defaultFont", font(Font.PLAIN, 14));
        UIManager.put("Label.font", font(Font.PLAIN, 14));
        UIManager.put("Button.font", font(Font.BOLD, 13));
        UIManager.put("TextField.font", font(Font.PLAIN, 14));
        UIManager.put("TextArea.font", font(Font.PLAIN, 14));
        UIManager.put("PasswordField.font", font(Font.PLAIN, 14));
        UIManager.put("ComboBox.font", font(Font.PLAIN, 13));
        UIManager.put("TabbedPane.font", font(Font.BOLD, 13));
        UIManager.put("ToolTip.font", font(Font.PLAIN, 12));

        UIManager.put("Panel.background", surface());
        UIManager.put("Label.foreground", text());
        UIManager.put("TitledBorder.titleColor", textMuted());
        UIManager.put("OptionPane.background", surface());
        UIManager.put("OptionPane.messageForeground", text());

        UIManager.put("TextField.background", fieldBackground());
        UIManager.put("TextField.foreground", text());
        UIManager.put("TextField.caretForeground", text());
        UIManager.put("TextField.inactiveBackground", surfaceAlt());
        UIManager.put("TextField.disabledBackground", surfaceAlt());
        UIManager.put("TextField.inactiveForeground", textMuted());

        UIManager.put("TextArea.background", fieldBackground());
        UIManager.put("TextArea.foreground", text());
        UIManager.put("TextArea.caretForeground", text());
        UIManager.put("TextArea.inactiveBackground", surfaceAlt());
        UIManager.put("TextArea.inactiveForeground", textMuted());

        UIManager.put("PasswordField.background", fieldBackground());
        UIManager.put("PasswordField.foreground", text());
        UIManager.put("PasswordField.caretForeground", text());
        UIManager.put("PasswordField.inactiveBackground", surfaceAlt());

        UIManager.put("ComboBox.background", fieldBackground());
        UIManager.put("ComboBox.foreground", text());
        UIManager.put("ComboBox.buttonBackground", surfaceAlt());
        UIManager.put("ComboBox.buttonEditableBackground", surfaceAlt());
        UIManager.put("ComboBox.buttonArrowColor", textMuted());
        UIManager.put("ComboBox.selectionBackground", accentSoft());
        UIManager.put("ComboBox.selectionForeground", text());
        UIManager.put("ComboBox.disabledBackground", surfaceAlt());
        UIManager.put("ComboBox.disabledForeground", textMuted());

        UIManager.put("Button.background", surfaceAlt());
        UIManager.put("Button.foreground", text());
        UIManager.put("Button.hoverBackground", accentSoft());
        UIManager.put("Button.pressedBackground", accent());
        UIManager.put("Button.borderColor", border());
        UIManager.put("Button.focusedBorderColor", accent());
        UIManager.put("Button.disabledBackground", surface());
        UIManager.put("Button.disabledText", textMuted());
        UIManager.put("Button.default.background", primary());
        UIManager.put("Button.default.foreground", primaryText());
        UIManager.put("Button.default.hoverBackground", primaryHover());
        UIManager.put("Button.default.borderColor", primary());

        UIManager.put("TabbedPane.background", surface());
        UIManager.put("TabbedPane.foreground", textMuted());
        UIManager.put("TabbedPane.selectedBackground", surfaceAlt());
        UIManager.put("TabbedPane.selectedForeground", text());
        UIManager.put("TabbedPane.hoverColor", surfaceAlt());
        UIManager.put("TabbedPane.underlineColor", accent());
        UIManager.put("TabbedPane.contentAreaColor", border());

        UIManager.put("CheckBox.background", surface());
        UIManager.put("CheckBox.foreground", text());
        UIManager.put("List.background", surface());
        UIManager.put("List.foreground", text());
        UIManager.put("List.selectionBackground", accentSoft());
        UIManager.put("List.selectionForeground", text());
        UIManager.put("SplitPane.background", surface());
        UIManager.put("SplitPaneDivider.draggingColor", accent());

        UIManager.put("Table.background", surface());
        UIManager.put("Table.foreground", text());
        UIManager.put("Table.selectionBackground", accentSoft());
        UIManager.put("Table.selectionForeground", text());
        UIManager.put("Table.gridColor", border());
        UIManager.put("TableHeader.background", surfaceAlt());
        UIManager.put("TableHeader.foreground", textMuted());
        UIManager.put("PopupMenu.background", surface());
        UIManager.put("PopupMenu.foreground", text());
        UIManager.put("PopupMenu.border", BorderFactory.createLineBorder(border()));
        UIManager.put("MenuItem.background", surface());
        UIManager.put("MenuItem.foreground", text());
        UIManager.put("MenuItem.selectionBackground", accentSoft());
        UIManager.put("MenuItem.selectionForeground", text());
        UIManager.put("ScrollPane.background", surface());
        UIManager.put("Viewport.background", surface());
    }

    public static Font font(int style, float size) {
        return new Font(resolveFontFamily(), style, Math.round(size));
    }

    public static void setPreferredFontFamily(String family) {
        preferredFontFamily = (family == null || family.isBlank()) ? "Inter" : family.trim();
        install();
    }

    public static String getPreferredFontFamily() {
        return preferredFontFamily;
    }

    public static Font titleFont() {
        return font(Font.BOLD, 28);
    }

    public static Font subtitleFont() {
        return font(Font.PLAIN, 15);
    }

    public static Font fieldFont() {
        return font(Font.PLAIN, 15);
    }

    public static Font errorFont() {
        return font(Font.BOLD, 12);
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "Non renseigné" : DATE_FORMAT.format(date);
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "Non renseigné" : DATE_TIME_FORMAT.format(dateTime);
    }

    public static ImageIcon icon(Icon icon, int size) {
        return lucideIcon(icon.symbol, size, primary());
    }

    public static ImageIcon loginHero(int width, int height) {
        return ImageTools.loadIcon(AUTH_IMAGE_ROOT + "/login-hero.png", width, height);
    }

    /** Retourne l'avatar correspondant au rôle de la session. */
    public static ImageIcon avatar(Role role, int size) {
        int column = role == Role.MEDECIN ? 0 : role == Role.SECRETAIRE ? 1 : 2;
        return ImageTools.loadSpriteCell(AVATAR_SHEET, 3, 2, column, 0, size, size);
    }

    public static javax.swing.Icon symbol(Symbol symbol, int size, Color color) {
        return lucideIcon(symbol, size, color);
    }

    public static javax.swing.Icon logo(int size) {
        return new ToothLogoIcon(size);
    }

    public static JButton actionButton(String text, Symbol symbol, boolean primary) {
        Color bg = primary ? primary() : surfaceAlt();
        Color hoverBg = primary ? primaryHover() : accentSoft();
        Color fg = primary ? primaryText() : text();
        Color borderColor = primary ? primary() : border();
        return new ModernButton(text, symbol(symbol, 17, fg), bg, hoverBg, fg, borderColor, 12);
    }

    public static JButton primaryButton(String text, Icon icon) {
        var button = new ModernButton(
                text,
                lucideIcon(icon.symbol, 18, primaryText()),
                primary(),
                primaryHover(),
                primaryText(),
                primary(),
                12);
        button.setPreferredSize(new Dimension(176, 44));
        return button;
    }

    public static JButton secondaryButton(String text, Icon icon) {
        var button = new ModernButton(
                text,
                lucideIcon(icon.symbol, 18, text()),
                surfaceAlt(),
                accentSoft(),
                text(),
                border(),
                12);
        button.setPreferredSize(new Dimension(156, 44));
        return button;
    }

    public static JButton chipButton(String text) {
        var button = new ModernButton(
                text,
                null,
                accentSoft(),
                accent(),
                isDark() ? accent() : primary(),
                border(),
                20);
        button.setFont(font(Font.BOLD, 12));
        button.setBorder(new EmptyBorder(6, 12, 6, 12));
        return button;
    }

    public static void style(CustomTextField field) {
        field.setFont(fieldFont());
        field.setGainFont(fieldFont());
        field.setLostFont(font(Font.PLAIN, 14));
        field.setGainColor(text());
        field.setLostColor(textMuted());
        field.setBackgroundColor(fieldBackground());
        field.setBorderColor(border());
        field.setCaretColor(text());
        field.setArcWeight(12);
        configureFieldSize(field);
    }

    public static void style(CustomPasswordField field) {
        field.setFont(fieldFont());
        field.setGainFont(fieldFont());
        field.setLostFont(font(Font.PLAIN, 14));
        field.setGainColor(text());
        field.setLostColor(textMuted());
        field.setBackgroundColor(fieldBackground());
        field.setBorderColor(border());
        field.setCaretColor(text());
        field.setArc(12, 12);
        configureFieldSize(field);
    }

    public static void showFieldError(CustomTextField field, boolean hasError) {
        field.setBorderColor(hasError ? ERROR : border());
        field.repaint();
    }

    public static void showFieldError(CustomPasswordField field, boolean hasError) {
        field.setBorderColor(hasError ? ERROR : border());
        field.repaint();
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border()),
                new EmptyBorder(SPACE_MD, SPACE_MD, SPACE_MD, SPACE_MD));
    }

    private static void configureFieldSize(JComponent field) {
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, FIELD_HEIGHT));
        field.setPreferredSize(new Dimension(340, FIELD_HEIGHT));
    }

    private static String resolveFontFamily() {
        String[] candidates = {preferredFontFamily, "Inter", "Segoe UI", "Ubuntu", "Noto Sans", Font.SANS_SERIF};
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String candidate : candidates) {
            for (String family : available) {
                if (candidate.equalsIgnoreCase(family)) {
                    return family;
                }
            }
        }
        return Font.SANS_SERIF;
    }

    private static ImageIcon lucideIcon(Symbol symbol, int size, Color color) {
        var key = new LucideIconKey(symbol, size, color.getRGB());
        return LUCIDE_ICON_CACHE.computeIfAbsent(key, ignored -> createLucideIcon(symbol, size, color));
    }

    private static ImageIcon createLucideIcon(Symbol symbol, int size, Color color) {
        var path = LUCIDE_ICON_ROOT + symbol.resourceName + ".png";
        try (var input = Theme.class.getResourceAsStream(path)) {
            if (input == null) {
                throw new IllegalStateException("Icône Lucide introuvable : " + path);
            }
            var source = ImageIO.read(input);
            if (source == null) {
                throw new IllegalStateException("Impossible de décoder l'icône Lucide : " + path);
            }
            var tinted = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            var graphics = tinted.createGraphics();
            try {
                graphics.setRenderingHint(
                        RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                graphics.setRenderingHint(
                        RenderingHints.KEY_RENDERING,
                        RenderingHints.VALUE_RENDER_QUALITY);
                graphics.drawImage(source, 0, 0, size, size, null);
                graphics.setComposite(AlphaComposite.SrcIn);
                graphics.setColor(color);
                graphics.fillRect(0, 0, size, size);
            } finally {
                graphics.dispose();
            }
            return new ImageIcon(tinted);
        } catch (IOException exception) {
            throw new IllegalStateException("Impossible de charger l'icône Lucide " + path, exception);
        }
    }

    private record LucideIconKey(Symbol symbol, int size, int colorRgb) { }
}
