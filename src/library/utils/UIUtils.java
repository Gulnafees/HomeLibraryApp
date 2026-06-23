package library.utils;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/**
 * UI component factory and painting utilities.
 * Creates modern, themed Swing components.
 */
public final class UIUtils {

    private UIUtils() {}

    // ── Panels / Cards ───────────────────────────────────────────────────────

    /** Creates a white card with rounded corners and shadow. */
    public static JPanel card() {
        return new RoundedCard(12);
    }

    /** Creates a simple rounded panel with given background. */
    public static JPanel roundedPanel(Color bg, int arc) {
        RoundedPanel p = new RoundedPanel(bg, arc);
        p.setLayout(new BorderLayout());
        return p;
    }

    /** Creates a stat card panel with colored accent top bar. */
    public static JPanel statCard(String value, String label, Color accentColor) {
        JPanel card = new RoundedCard(12);
        card.setLayout(new BorderLayout(0, 6));
        card.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel val = new JLabel(value);
        val.setFont(Theme.FONT_STAT);
        val.setForeground(accentColor);

        JLabel lbl = new JLabel(label.toUpperCase());
        lbl.setFont(Theme.FONT_SMALL);
        lbl.setForeground(Theme.TEXT_MUTED);

        card.add(val, BorderLayout.CENTER);
        card.add(lbl, BorderLayout.SOUTH);

        // Colored accent strip at top
        JPanel strip = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(accentColor);
                g2.fillRoundRect(0, 0, getWidth(), 5, 4, 4);
                g2.fillRect(0, 2, getWidth(), 3);
            }
        };
        strip.setPreferredSize(new Dimension(0, 5));
        strip.setOpaque(false);
        card.add(strip, BorderLayout.NORTH);

        return card;
    }

    // ── Buttons ───────────────────────────────────────────────────────────────

    public static JButton primaryButton(String text) {
        return styledButton(text, Theme.ACCENT, Color.WHITE);
    }

    public static JButton successButton(String text) {
        return styledButton(text, Theme.SUCCESS, Color.WHITE);
    }

    public static JButton dangerButton(String text) {
        return styledButton(text, Theme.DANGER, Color.WHITE);
    }

    public static JButton secondaryButton(String text) {
        return styledButton(text, Theme.CARD_BG, Theme.TEXT_PRIMARY);
    }

    public static JButton warningButton(String text) {
        return styledButton(text, Theme.WARNING, Color.WHITE);
    }

    public static JButton iconButton(String icon, String tooltip) {
        JButton btn = new JButton(icon) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isPressed()) {
                    g2.setColor(Theme.ACCENT_LIGHT);
                } else if (getModel().isRollover()) {
                    g2.setColor(Theme.withAlpha(Theme.ACCENT, 20));
                } else {
                    g2.setColor(new Color(0, 0, 0, 0));
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(Theme.FONT_BODY);
        btn.setForeground(Theme.TEXT_SECONDARY);
        btn.setToolTipText(tooltip);
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setBorder(new EmptyBorder(6, 10, 6, 10));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private static JButton styledButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color paint = getModel().isPressed() ? bg.darker()
                            : getModel().isRollover() ? bg.darker()
                            : bg;
                g2.setColor(paint);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(Theme.FONT_BODY);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setBorder(new EmptyBorder(9, 18, 9, 18));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    // ── Text Fields ───────────────────────────────────────────────────────────

    /** Creates a styled text field with placeholder support. */
    public static JTextField textField(String placeholder) {
        JTextField f = new JTextField() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && !placeholder.isBlank()) {
                    Graphics2D g2 = (Graphics2D) g;
                    g2.setColor(Theme.TEXT_MUTED);
                    g2.setFont(Theme.FONT_BODY.deriveFont(Font.ITALIC));
                    FontMetrics fm = g2.getFontMetrics();
                    int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(placeholder, getInsets().left + 2, y);
                }
            }
        };
        styleTextField(f);
        return f;
    }

    public static JPasswordField passwordField(String placeholder) {
        JPasswordField f = new JPasswordField() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getPassword().length == 0 && !placeholder.isBlank()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(Theme.TEXT_MUTED);
                    g2.setFont(Theme.FONT_BODY.deriveFont(Font.ITALIC));
                    FontMetrics fm = g2.getFontMetrics();
                    int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(placeholder, getInsets().left + 2, y);
                    g2.dispose();
                }
            }
        };
        styleTextField(f);
        // Use a widely supported font so hidden-password dots render correctly.
        f.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, Theme.FONT_BODY.getSize()));
        f.setEchoChar('•');
        return f;
    }

    private static void styleTextField(JTextField f) {
        f.setFont(Theme.FONT_BODY);
        f.setBackground(Theme.INPUT_BG);
        f.setForeground(Theme.TEXT_PRIMARY);
        f.setCaretColor(Theme.ACCENT);
        f.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(Theme.INPUT_BORDER, 6),
            new EmptyBorder(8, 12, 8, 12)
        ));
    }

    /** Creates a styled JComboBox. */
    public static <T> JComboBox<T> comboBox(T[] items) {
        JComboBox<T> box = new JComboBox<>(items);
        box.setFont(Theme.FONT_BODY);
        box.setBackground(Theme.INPUT_BG);
        box.setForeground(Theme.TEXT_PRIMARY);
        box.setBorder(new EmptyBorder(4, 4, 4, 4));
        return box;
    }

    // ── Table Styling ─────────────────────────────────────────────────────────

    public static void styleTable(JTable table) {
        table.setFont(Theme.FONT_BODY);
        table.setRowHeight(36);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(Theme.TABLE_BORDER);
        table.setBackground(Theme.CARD_BG);
        table.setForeground(Theme.TEXT_PRIMARY);
        table.setSelectionBackground(Theme.ACCENT_LIGHT);
        table.setSelectionForeground(Theme.ACCENT);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setAutoCreateRowSorter(true);

        // Header
        JTableHeader header = table.getTableHeader();
        header.setFont(Theme.FONT_SUBHEAD);
        header.setBackground(Theme.TABLE_HEADER_BG);
        header.setForeground(Theme.TEXT_SECONDARY);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.TABLE_BORDER));
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 38));

        // Alternating row renderer
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                    boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                if (!sel) {
                    setBackground(row % 2 == 0 ? Theme.CARD_BG : Theme.TABLE_ROW_ALT);
                    setForeground(Theme.TEXT_PRIMARY);
                } else {
                    setBackground(Theme.ACCENT_LIGHT);
                    setForeground(Theme.ACCENT.darker());
                }
                setBorder(new EmptyBorder(0, 12, 0, 12));
                setFont(Theme.FONT_BODY);
                return this;
            }
        });
    }

    /** Wraps a JTable in a styled scroll pane. */
    public static JScrollPane scrollTable(JTable table) {
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(Theme.CARD_BORDER));
        sp.getViewport().setBackground(Theme.CARD_BG);
        return sp;
    }

    // ── Labels ────────────────────────────────────────────────────────────────

    public static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_HEADING);
        l.setForeground(Theme.TEXT_PRIMARY);
        return l;
    }

    public static JLabel subLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_SMALL);
        l.setForeground(Theme.TEXT_MUTED);
        return l;
    }

    public static JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_SUBHEAD);
        l.setForeground(Theme.TEXT_SECONDARY);
        return l;
    }

    // ── Dividers / Spacers ────────────────────────────────────────────────────

    public static JPanel divider() {
        JPanel p = new JPanel();
        p.setBackground(Theme.SEPARATOR);
        p.setPreferredSize(new Dimension(0, 1));
        return p;
    }

    public static Component vSpace(int h) { return Box.createVerticalStrut(h); }
    public static Component hSpace(int w) { return Box.createHorizontalStrut(w); }

    // ── Page Header Bar ───────────────────────────────────────────────────────

    /** Creates the top section title strip shown above each panel's content. */
    public static JPanel pageHeader(String title, String subtitle) {
        JPanel p = new JPanel(new BorderLayout(0, 3));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(0, 0, 16, 0));

        JLabel t = sectionTitle(title);
        p.add(t, BorderLayout.NORTH);
        if (subtitle != null && !subtitle.isBlank()) {
            JLabel s = subLabel(subtitle);
            p.add(s, BorderLayout.CENTER);
        }
        return p;
    }

    // ── Badges ────────────────────────────────────────────────────────────────

    public static JLabel badge(String text, Color bg, Color fg) {
        JLabel l = new JLabel(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        l.setForeground(fg);
        l.setBorder(new EmptyBorder(3, 9, 3, 9));
        l.setOpaque(false);
        return l;
    }

    public static JLabel successBadge(String text) { return badge(text, Theme.SUCCESS_LIGHT, Theme.SUCCESS.darker()); }
    public static JLabel warningBadge(String text) { return badge(text, Theme.WARNING_LIGHT, Theme.WARNING.darker()); }
    public static JLabel dangerBadge(String text)  { return badge(text, Theme.DANGER_LIGHT,  Theme.DANGER.darker()); }
    public static JLabel infoBadge(String text)    { return badge(text, Theme.ACCENT_LIGHT,  Theme.ACCENT.darker()); }

    // ── Column Width Auto-Fit ─────────────────────────────────────────────────

    public static void autoFitColumns(JTable table) {
        TableColumnModel cm = table.getColumnModel();
        for (int col = 0; col < table.getColumnCount(); col++) {
            int width = 80;
            // Header
            TableColumn column = cm.getColumn(col);
            String hdr = String.valueOf(table.getColumnName(col)).toLowerCase();
            if (hdr.contains("title")) width = 220;
            else if (hdr.contains("author")) width = 160;
            else if (hdr.contains("status") || hdr.contains("availability")) width = 120;
            else if (hdr.contains("shelf") || hdr.contains("location")) width = 140;
            else if (hdr.contains("borrower") || hdr.contains("borrowed")) width = 130;
            else if (hdr.contains("date")) width = 100;
            else if (hdr.contains("price") || hdr.contains("id")) width = 80;
            else if (hdr.contains("genre") || hdr.contains("language")) width = 110;
            column.setPreferredWidth(width);
        }
    }

    // ── Inner classes ─────────────────────────────────────────────────────────

    /** Rounded-corner card panel with drop shadow. */
    public static class RoundedCard extends JPanel {
        private final int arc;

        public RoundedCard(int arc) {
            this.arc = arc;
            setOpaque(false);
            setBorder(new EmptyBorder(0, 0, 6, 6)); // shadow offset
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth() - 6;
            int h = getHeight() - 6;

            // Shadow
            for (int i = 4; i >= 0; i--) {
                g2.setColor(new Color(0, 0, 0, 8 - i));
                g2.fillRoundRect(i + 2, i + 2, w - i * 2 + 2, h - i * 2 + 2, arc, arc);
            }

            // Card body
            g2.setColor(Theme.CARD_BG);
            g2.fillRoundRect(0, 0, w, h, arc, arc);

            // Border
            g2.setColor(Theme.CARD_BORDER);
            g2.setStroke(new BasicStroke(0.8f));
            g2.drawRoundRect(0, 0, w, h, arc, arc);

            g2.dispose();
        }
    }

    /** Panel with a simple rounded background, no shadow. */
    public static class RoundedPanel extends JPanel {
        private final Color bg;
        private final int arc;

        public RoundedPanel(Color bg, int arc) {
            this.bg = bg;
            this.arc = arc;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.dispose();
        }
    }

    /** A rounded border for text fields and combo boxes. */
    public static class RoundedBorder extends AbstractBorder {
        private final Color color;
        private final int arc;

        public RoundedBorder(Color color, int arc) {
            this.color = color;
            this.arc = arc;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(x, y, w - 1, h - 1, arc, arc);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) { return new Insets(1, 1, 1, 1); }
    }
}
