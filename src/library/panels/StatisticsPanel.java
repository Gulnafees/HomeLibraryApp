package library.panels;

import library.models.Person;
import library.services.LibraryManager;
import library.utils.Theme;
import library.utils.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.*;
import java.util.List;

/**
 * Statistics panel with custom-painted bar charts and a pie chart.
 * No external charting library required.
 */
public class StatisticsPanel extends JPanel {

    private final LibraryManager manager;
    private final Person user;

    // Chart panels updated on refresh
    private BarChartPanel genreChart, languageChart, statusChart;
    private PieChartPanel availPie;
    private TopAuthorsPanel authorsPanel;

    public StatisticsPanel(LibraryManager manager, Person user) {
        this.manager = manager;
        this.user    = user;
        setLayout(new BorderLayout());
        setBackground(Theme.CONTENT_BG);
        buildUI();
    }

    // ── Build ─────────────────────────────────────────────────────────────────

    private void buildUI() {
        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(24, 28, 24, 28));

        root.add(UIUtils.pageHeader("Statistics", "Visual breakdown of your library collection"));
        root.add(Box.createVerticalStrut(16));

        // ─ Row 1: two bar charts side by side ─
        JPanel row1 = new JPanel(new GridLayout(1, 2, 16, 0));
        row1.setOpaque(false);
        row1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 280));
        row1.setAlignmentX(Component.LEFT_ALIGNMENT);

        genreChart    = new BarChartPanel("Books by Genre",    Theme.ACCENT);
        languageChart = new BarChartPanel("Books by Language", Theme.SUCCESS);
        row1.add(wrapChart(genreChart));
        row1.add(wrapChart(languageChart));
        root.add(row1);
        root.add(Box.createVerticalStrut(16));

        // ─ Row 2: status bar chart + availability pie ─
        JPanel row2 = new JPanel(new GridLayout(1, 2, 16, 0));
        row2.setOpaque(false);
        row2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 280));
        row2.setAlignmentX(Component.LEFT_ALIGNMENT);

        statusChart = new BarChartPanel("Reading Status", Theme.PURPLE);
        availPie    = new PieChartPanel("Availability");
        row2.add(wrapChart(statusChart));
        row2.add(wrapChart(availPie));
        root.add(row2);
        root.add(Box.createVerticalStrut(16));

        // ─ Row 3: top authors ─
        authorsPanel = new TopAuthorsPanel();
        JPanel authCard = wrapChart(authorsPanel);
        authCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        authCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));
        root.add(authCard);

        JScrollPane scroll = new JScrollPane(root);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.CONTENT_BG);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        add(scroll, BorderLayout.CENTER);

        refresh();
    }

    private JPanel wrapChart(JPanel chart) {
        UIUtils.RoundedCard card = new UIUtils.RoundedCard(12);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(16, 16, 16, 16));
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    // ── Refresh ───────────────────────────────────────────────────────────────

    public void refresh() {
        genreChart.setData(manager.countByGenre());
        languageChart.setData(manager.countByLanguage());
        statusChart.setData(manager.countByStatus());

        Map<String, Integer> avail = new LinkedHashMap<>();
        avail.put("Available", (int) manager.availableBooks());
        avail.put("Lent Out",  (int) manager.lentBooks());
        availPie.setData(avail);

        authorsPanel.setData(manager.topAuthors(8));
        repaint();
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Inner chart classes
    // ══════════════════════════════════════════════════════════════════════════

    /** Horizontal bar chart. */
    static class BarChartPanel extends JPanel {
        private final String title;
        private final Color barColor;
        private Map<String, Integer> data = new LinkedHashMap<>();

        static final int BAR_H = 22;
        static final int PAD   = 12;
        static final int LABEL_W = 130;

        BarChartPanel(String title, Color barColor) {
            this.title    = title;
            this.barColor = barColor;
            setOpaque(false);
        }

        void setData(Map<String, Integer> d) {
            data = new LinkedHashMap<>(d);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // Title
            g2.setFont(Theme.FONT_SUBHEAD);
            g2.setColor(Theme.TEXT_PRIMARY);
            g2.drawString(title, PAD, PAD + 14);

            if (data.isEmpty()) {
                g2.setFont(Theme.FONT_BODY);
                g2.setColor(Theme.TEXT_MUTED);
                g2.drawString("No data", PAD, h / 2);
                g2.dispose();
                return;
            }

            int maxVal = data.values().stream().mapToInt(Integer::intValue).max().orElse(1);
            int barAreaW = w - LABEL_W - PAD * 3;
            int startY   = PAD + 30;

            List<Map.Entry<String, Integer>> entries = new ArrayList<>(data.entrySet());
            // Sort by value descending
            entries.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
            int limit = Math.min(entries.size(), (h - startY - PAD) / (BAR_H + 6));

            for (int i = 0; i < limit; i++) {
                Map.Entry<String, Integer> e = entries.get(i);
                int y = startY + i * (BAR_H + 6);

                // Label
                g2.setFont(Theme.FONT_SMALL);
                g2.setColor(Theme.TEXT_SECONDARY);
                String lbl = truncate(e.getKey(), 18);
                g2.drawString(lbl, PAD, y + BAR_H - 6);

                // Background track
                g2.setColor(Theme.withAlpha(barColor, 20));
                g2.fillRoundRect(PAD + LABEL_W, y, barAreaW, BAR_H - 4, 4, 4);

                // Bar fill
                int fillW = (int) ((double) e.getValue() / maxVal * barAreaW);
                g2.setColor(barColor);
                g2.fillRoundRect(PAD + LABEL_W, y, Math.max(fillW, 6), BAR_H - 4, 4, 4);

                // Value
                g2.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
                g2.setColor(Theme.TEXT_PRIMARY);
                g2.drawString(String.valueOf(e.getValue()),
                        PAD + LABEL_W + fillW + 5, y + BAR_H - 6);
            }
            g2.dispose();
        }

        private String truncate(String s, int max) {
            return s.length() > max ? s.substring(0, max - 1) + "…" : s;
        }
    }

    /** Pie / donut chart. */
    static class PieChartPanel extends JPanel {
        private final String title;
        private Map<String, Integer> data = new LinkedHashMap<>();

        private static final Color[] SLICE_COLORS = {
            new Color(0x3b82f6), new Color(0xf59e0b), new Color(0x22c55e),
            new Color(0xef4444), new Color(0x8b5cf6), new Color(0x06b6d4),
            new Color(0xf43f5e), new Color(0x10b981)
        };

        PieChartPanel(String title) {
            this.title = title;
            setOpaque(false);
        }

        void setData(Map<String, Integer> d) {
            data = new LinkedHashMap<>(d);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();

            // Title
            g2.setFont(Theme.FONT_SUBHEAD);
            g2.setColor(Theme.TEXT_PRIMARY);
            g2.drawString(title, 12, 26);

            if (data.isEmpty()) { g2.dispose(); return; }

            int total = data.values().stream().mapToInt(Integer::intValue).sum();
            if (total == 0) { g2.dispose(); return; }

            int pieSize = Math.min(w / 2, h - 60);
            int px = 20, py = 40;
            double start = 0;
            int ci = 0;

            List<Map.Entry<String, Integer>> entries = new ArrayList<>(data.entrySet());
            for (Map.Entry<String, Integer> e : entries) {
                double sweep = 360.0 * e.getValue() / total;
                Color c = SLICE_COLORS[ci % SLICE_COLORS.length];
                g2.setColor(c);
                g2.fillArc(px, py, pieSize, pieSize, (int) start, (int) Math.ceil(sweep));
                start += sweep;
                ci++;
            }

            // Donut hole
            int holeSize = pieSize / 2;
            int hx = px + pieSize / 2 - holeSize / 2;
            int hy = py + pieSize / 2 - holeSize / 2;
            g2.setColor(Theme.CARD_BG);
            g2.fillOval(hx, hy, holeSize, holeSize);

            // Center text
            g2.setFont(Theme.FONT_HEADING);
            g2.setColor(Theme.TEXT_PRIMARY);
            String tot = String.valueOf(total);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(tot, px + pieSize / 2 - fm.stringWidth(tot) / 2, py + pieSize / 2 + 6);

            // Legend
            int lx = px + pieSize + 20, ly = py + 10;
            ci = 0;
            for (Map.Entry<String, Integer> e : entries) {
                Color c = SLICE_COLORS[ci % SLICE_COLORS.length];
                g2.setColor(c);
                g2.fillRoundRect(lx, ly, 10, 10, 3, 3);
                g2.setFont(Theme.FONT_SMALL);
                g2.setColor(Theme.TEXT_PRIMARY);
                int pct = (int) Math.round(100.0 * e.getValue() / total);
                g2.drawString(truncate(e.getKey(), 14) + "  " + pct + "%", lx + 16, ly + 10);
                ly += 20;
                ci++;
            }
            g2.dispose();
        }

        private String truncate(String s, int max) {
            return s.length() > max ? s.substring(0, max - 1) + "…" : s;
        }
    }

    /** Horizontal bar list for top authors. */
    static class TopAuthorsPanel extends JPanel {
        private Map<String, Integer> data = new LinkedHashMap<>();

        TopAuthorsPanel() { setOpaque(false); }

        void setData(Map<String, Integer> d) {
            data = new LinkedHashMap<>(d);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            g2.setFont(Theme.FONT_SUBHEAD);
            g2.setColor(Theme.TEXT_PRIMARY);
            g2.drawString("Top Authors", 12, 26);

            if (data.isEmpty()) {
                g2.setFont(Theme.FONT_BODY);
                g2.setColor(Theme.TEXT_MUTED);
                g2.drawString("No data", 12, 60);
                g2.dispose();
                return;
            }

            int maxVal = data.values().stream().mapToInt(Integer::intValue).max().orElse(1);
            int w = getWidth(), startY = 40, barH = 20;
            int LABEL_W = 180, PAD = 12;
            int barAreaW = w - LABEL_W - PAD * 3 - 40;

            List<Map.Entry<String, Integer>> entries = new ArrayList<>(data.entrySet());
            int limit = Math.min(entries.size(), 8);

            Color[] colors = {Theme.ACCENT, Theme.SUCCESS, Theme.PURPLE, Theme.WARNING,
                              new Color(0x06b6d4), new Color(0xf43f5e), Theme.DANGER, new Color(0x10b981)};

            for (int i = 0; i < limit; i++) {
                Map.Entry<String, Integer> e = entries.get(i);
                int y = startY + i * (barH + 8);
                Color c = colors[i % colors.length];

                // Rank badge
                g2.setColor(c);
                g2.fillRoundRect(PAD, y + 2, 20, barH - 4, 4, 4);
                g2.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
                g2.setColor(Color.WHITE);
                String rank = String.valueOf(i + 1);
                g2.drawString(rank, PAD + (20 - g2.getFontMetrics().stringWidth(rank)) / 2, y + barH - 6);

                // Label
                g2.setFont(Theme.FONT_SMALL);
                g2.setColor(Theme.TEXT_SECONDARY);
                String auth = truncate(e.getKey(), 22);
                g2.drawString(auth, PAD + 26, y + barH - 6);

                // Bar track
                g2.setColor(Theme.withAlpha(c, 20));
                g2.fillRoundRect(PAD + LABEL_W, y, barAreaW, barH - 4, 4, 4);

                // Bar fill
                int fillW = (int) ((double) e.getValue() / maxVal * barAreaW);
                g2.setColor(c);
                g2.fillRoundRect(PAD + LABEL_W, y, Math.max(fillW, 6), barH - 4, 4, 4);

                // Count
                g2.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
                g2.setColor(Theme.TEXT_PRIMARY);
                String cnt = e.getValue() + " books";
                g2.drawString(cnt, PAD + LABEL_W + fillW + 5, y + barH - 6);
            }
            g2.dispose();
        }

        private String truncate(String s, int max) {
            return s == null ? "" : s.length() > max ? s.substring(0, max - 1) + "…" : s;
        }
    }
}
