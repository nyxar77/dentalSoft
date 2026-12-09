package ma.dentalSoft.ui.palette.alert;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import ma.dentalSoft.ui.palette.Theme;

/** Boîtes de dialogue modales stylisées (info, succès, avertissement, erreur, confirmation). */
public final class Alert {

    private Alert() {}

    private static final Color INFO_BG = new Color(52, 152, 219);
    private static final Color SUCCESS_BG = new Color(17, 69, 119);
    private static final Color WARNING_BG = new Color(241, 196, 15);
    private static final Color ERROR_BG = new Color(231, 76, 60);

    private static final int MSG_WIDTH = 480;
    private static final int MSG_HEIGHT = 180;

    public static void info(Component parent, String message) {
        show(parent, "Information", message, INFO_BG, false);
    }

    public static void success(Component parent, String message) {
        show(parent, "Succès", message, SUCCESS_BG, false);
    }

    public static void warning(Component parent, String message) {
        show(parent, "Attention", message, WARNING_BG, false);
    }

    public static void error(Component parent, String message) {
        show(parent, "Erreur", message, ERROR_BG, false);
    }

    public static boolean confirm(Component parent, String message) {
        return show(parent, "Confirmation", message, INFO_BG, true);
    }

    private static boolean show(
            Component parent,
            String title,
            String message,
            Color headerColor,
            boolean confirm) {
        final boolean[] result = {false};

        Window owner = (parent != null) ? SwingUtilities.getWindowAncestor(parent) : null;

        JDialog dialog = new JDialog(owner, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setLayout(new BorderLayout());
        dialog.setBackground(Theme.SURFACE);

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(headerColor);
        header.setBorder(new EmptyBorder(10, 12, 10, 12));

        JLabel lblIcon = new JLabel(Theme.symbol(symbolFor(title), 24, Color.WHITE));
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(Theme.font(Font.BOLD, 16));
        lblTitle.setForeground(Color.WHITE);

        JButton btClose = createHeaderCloseButton();
        btClose.addActionListener(e -> dialog.dispose());

        header.add(lblIcon, BorderLayout.WEST);
        header.add(lblTitle, BorderLayout.CENTER);
        header.add(btClose, BorderLayout.EAST);

        makeDraggable(dialog, header);

        JTextArea area = new JTextArea(message);
        area.setFont(Theme.font(Font.PLAIN, 14));
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setForeground(Theme.TEXT);
        area.setBorder(new EmptyBorder(12, 12, 12, 12));

        JScrollPane sp = new JScrollPane(area);
        sp.setBorder(new EmptyBorder(0, 0, 0, 0));
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setPreferredSize(new Dimension(MSG_WIDTH, MSG_HEIGHT));
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(Theme.SURFACE);
        body.setBorder(new EmptyBorder(12, 12, 12, 12));
        body.add(sp, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        footer.setBackground(Theme.SURFACE);

        JButton btnOk = createButton(confirm ? "Oui" : "OK");
        btnOk.addActionListener(e -> {
            result[0] = true;
            dialog.dispose();
        });
        footer.add(btnOk);

        JButton btnNo = null;
        if (confirm) {
            btnNo = createButton("Non");
            btnNo.addActionListener(e -> dialog.dispose());
            footer.add(btnNo);
        }

        installDialogKeyBindings(dialog, btnOk, btnNo);

        dialog.add(header, BorderLayout.NORTH);
        dialog.add(body, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);

        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);

        return result[0];
    }

    private static JButton createButton(String text) {
        JButton btn = Theme.actionButton(
                text,
                "Non".equals(text) ? Theme.Symbol.CANCEL_ACTION : Theme.Symbol.SAVE,
                !"Non".equals(text));
        btn.setFont(Theme.font(Font.PLAIN, 14));
        btn.setFocusPainted(false);
        btn.setPreferredSize(new Dimension(110, 34));
        return btn;
    }

    private static Theme.Symbol symbolFor(String title) {
        return switch (title) {
            case "Succès" -> Theme.Symbol.SAVE;
            case "Attention" -> Theme.Symbol.EMERGENCY;
            case "Erreur" -> Theme.Symbol.CANCEL_ACTION;
            case "Confirmation" -> Theme.Symbol.DETAILS;
            default -> Theme.Symbol.ABOUT;
        };
    }

    private static JButton createHeaderCloseButton() {
        JButton bt = new JButton(Theme.symbol(Theme.Symbol.CANCEL_ACTION, 16, Color.WHITE));
        bt.setToolTipText("Fermer");
        bt.setForeground(Color.WHITE);
        bt.setFocusPainted(false);
        bt.setBorderPainted(false);
        bt.setContentAreaFilled(false);
        bt.setOpaque(false);
        bt.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bt.setBorder(new EmptyBorder(0, 8, 0, 0));
        return bt;
    }

    private static void installDialogKeyBindings(JDialog dialog, JButton btnOk, JButton btnNo) {
        JRootPane root = dialog.getRootPane();
        InputMap im = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = root.getActionMap();

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "ALERT_OK");
        am.put("ALERT_OK", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                btnOk.doClick();
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "ALERT_CANCEL");
        am.put("ALERT_CANCEL", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (btnNo != null) {
                    btnNo.doClick();
                } else {
                    dialog.dispose();
                }
            }
        });
    }

    private static void makeDraggable(JDialog dialog, JComponent dragArea) {
        final Point[] click = {null};
        dragArea.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                click[0] = e.getPoint();
            }
        });
        dragArea.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (click[0] == null) {
                    return;
                }
                Point p = e.getLocationOnScreen();
                dialog.setLocation(p.x - click[0].x, p.y - click[0].y);
            }
        });
    }
}
