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
import javax.swing.BorderFactory;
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

/** Boîtes de dialogue modales stylisées compatibles mode Clair et Sombre. */
public final class Alert {

    private Alert() {}

    private static final Color INFO_BG = new Color(14, 116, 144);
    private static final Color SUCCESS_BG = new Color(13, 148, 136);
    private static final Color WARNING_BG = new Color(217, 119, 6);
    private static final Color ERROR_BG = new Color(220, 38, 38);

    private static final int DIALOG_WIDTH = 440;
    private static final int MSG_HEIGHT = 120;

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
        dialog.setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.surface());
        root.setBorder(BorderFactory.createLineBorder(Theme.border(), 1));

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(headerColor);
        header.setBorder(new EmptyBorder(12, 16, 12, 12));

        JLabel lblIcon = new JLabel(Theme.symbol(symbolFor(title), 20, Color.WHITE));
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(Theme.font(Font.BOLD, 15));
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
        area.setForeground(Theme.text());
        area.setBorder(new EmptyBorder(8, 8, 8, 8));

        JScrollPane sp = new JScrollPane(area);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setPreferredSize(new Dimension(DIALOG_WIDTH - 32, MSG_HEIGHT));
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(Theme.surface());
        body.setBorder(new EmptyBorder(12, 16, 8, 16));
        body.add(sp, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        footer.setBackground(Theme.surfaceAlt());
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.border()));

        JButton btnNo = null;
        if (confirm) {
            btnNo = Theme.actionButton("Non", Theme.Symbol.CANCEL_ACTION, false);
            btnNo.addActionListener(e -> dialog.dispose());
            footer.add(btnNo);
        }

        JButton btnOk = Theme.actionButton(confirm ? "Oui" : "OK", Theme.Symbol.SAVE, true);
        btnOk.addActionListener(e -> {
            result[0] = true;
            dialog.dispose();
        });
        footer.add(btnOk);

        installDialogKeyBindings(dialog, btnOk, btnNo);

        root.add(header, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setSize(new Dimension(DIALOG_WIDTH, dialog.getPreferredSize().height));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);

        return result[0];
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
