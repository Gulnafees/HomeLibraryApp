package library.panels;

import library.models.Book;
import library.models.LendingRecord;
import library.models.Person;
import library.services.LibraryManager;
import library.utils.Theme;
import library.utils.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.Locale;

/**
 * Dashboard panel – first thing users see after login.
 * Shows key stats, recent books, and recent lending activity.
 */
public class DashboardPanel extends JPanel {

    private final LibraryManager manager;
    private final Person user;

    // stat card value labels – updated on refresh
    private JLabel lblTotal, lblAvail, lblLent, lblReading, lblCompleted, lblValue;

    // recent tables
    private JPanel recentBooksPanel;
    private JPanel recentLendingPanel;

    public DashboardPanel(LibraryManager manager, Person user) {
        this.manager = manager;
        this.user    = user;
        setLayout(new BorderLayout());
        setBackground(Theme.CONTENT_BG);
        buildUI();
    }

    // ── Build ─────────────────────────────────────────────────────────────────

    private void buildUI() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(24, 28, 24, 28));

        // ─── Page header ───
        content.add(UIUtils.pageHeader("Dashboard",
                "Welcome back, " + user.getName() + "  —  " + user.roleName()));

        // ─── Stats row ───
        JPanel statsRow = buildStatsRow();
        statsRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(statsRow);
        content.add(Box.createVerticalStrut(24));

        // ─── Lower section: recent books + lending ───
        JPanel lowerRow = new JPanel(new GridLayout(1, 2, 18, 0));
        lowerRow.setOpaque(false);
        lowerRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 380));

        recentBooksPanel   = buildRecentBooksCard();
        recentLendingPanel = buildRecentLendingCard();

        lowerRow.add(recentBooksPanel);
        lowerRow.add(recentLendingPanel);
        lowerRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(lowerRow);
        content.add(Box.createVerticalStrut(24));

        // ─── Quick actions ───
        JPanel qaCard = buildQuickActionsCard();
        qaCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(qaCard);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.CONTENT_BG);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        add(scroll, BorderLayout.CENTER);
    }

    // ── Stats Row ─────────────────────────────────────────────────────────────

    private JPanel buildStatsRow() {
        JPanel row = new JPanel(new GridLayout(2, 3, 14, 14));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));

        lblTotal     = statCard(row, "Total Books",      Theme.ACCENT);
        lblAvail     = statCard(row, "Available",        Theme.SUCCESS);
        lblLent      = statCard(row, "Lent Out",         Theme.WARNING);
        lblReading   = statCard(row, "Currently Reading",Theme.PURPLE);
        lblCompleted = statCard(row, "Completed",        new Color(0x06b6d4));
        lblValue     = statCard(row, "Collection Value", new Color(0xf43f5e));

        updateStats();
        return row;
    }

    /** Creates a card and returns the value JLabel inside it for later update. */
    private JLabel statCard(JPanel parent, String label, Color accent) {
        UIUtils.RoundedCard card = new UIUtils.RoundedCard(12);
        card.setLayout(new BorderLayout(0, 4));
        card.setBorder(new EmptyBorder(18, 18, 14, 18));

        // Top accent strip
        JPanel strip = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(accent);
                g2.fillRoundRect(0, 0, getWidth(), 4, 3, 3);
                g2.fillRect(0, 2, getWidth(), 2);
                g2.dispose();
            }
        };
        strip.setOpaque(false);
        strip.setPreferredSize(new Dimension(0, 4));

        JLabel value = new JLabel("—");
        value.setFont(Theme.FONT_STAT);
        value.setForeground(accent);

        JLabel lbl = new JLabel(label.toUpperCase());
        lbl.setFont(Theme.FONT_SMALL);
        lbl.setForeground(Theme.TEXT_MUTED);

        card.add(strip,  BorderLayout.NORTH);
        card.add(value,  BorderLayout.CENTER);
        card.add(lbl,    BorderLayout.SOUTH);

        parent.add(card);
        return value;
    }

    private void updateStats() {
        lblTotal.setText(String.valueOf(manager.totalBooks()));
        lblAvail.setText(String.valueOf(manager.availableBooks()));
        lblLent.setText(String.valueOf(manager.lentBooks()));
        lblReading.setText(String.valueOf(manager.booksWithStatus("Reading")));
        lblCompleted.setText(String.valueOf(manager.booksWithStatus("Completed")));

        if (user.canViewPrices()) {
            lblValue.setText(String.format(Locale.US, "Rs %,.0f", manager.totalValue()));
        } else {
            lblValue.setText("Hidden");
        }
    }

    // ── Recent Books Card ─────────────────────────────────────────────────────

    private JPanel buildRecentBooksCard() {
        UIUtils.RoundedCard card = new UIUtils.RoundedCard(12);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(16, 16, 16, 16));

        JLabel heading = new JLabel("Recently Added");
        heading.setFont(Theme.FONT_SUBHEAD);
        heading.setForeground(Theme.TEXT_PRIMARY);

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(Theme.CARD_BG);

        populateRecentBooks(listPanel);

        JScrollPane sp = new JScrollPane(listPanel);
        sp.setBorder(null);
        sp.getViewport().setBackground(Theme.CARD_BG);

        card.add(heading, BorderLayout.NORTH);
        card.add(sp,      BorderLayout.CENTER);
        return card;
    }

    private void populateRecentBooks(JPanel panel) {
        panel.removeAll();
        List<Book> recent = manager.recentlyAdded(8);
        if (recent.isEmpty()) {
            JLabel empty = UIUtils.subLabel("No books yet. Add some from Library.");
            empty.setBorder(new EmptyBorder(10, 0, 0, 0));
            panel.add(empty);
        }
        for (Book b : recent) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setBackground(Theme.CARD_BG);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            row.setBorder(new EmptyBorder(6, 0, 6, 0));

            JLabel dot = new JLabel("●");
            dot.setFont(Theme.FONT_SMALL);
            dot.setForeground(Theme.ACCENT);
            dot.setPreferredSize(new Dimension(14, 20));

            JPanel info = new JPanel(new BorderLayout(0, 1));
            info.setBackground(Theme.CARD_BG);
            JLabel title = new JLabel(truncate(b.getTitle(), 32));
            title.setFont(Theme.FONT_BODY);
            title.setForeground(Theme.TEXT_PRIMARY);
            JLabel auth = new JLabel(b.getAuthor());
            auth.setFont(Theme.FONT_SMALL);
            auth.setForeground(Theme.TEXT_MUTED);
            info.add(title, BorderLayout.NORTH);
            info.add(auth,  BorderLayout.CENTER);

            Color badgeBg = b.isAvailable() ? Theme.SUCCESS_LIGHT : Theme.WARNING_LIGHT;
            Color badgeFg = b.isAvailable() ? Theme.SUCCESS.darker() : Theme.WARNING.darker();
            JLabel avail = UIUtils.badge(b.isAvailable() ? "Free" : "Lent", badgeBg, badgeFg);

            row.add(dot,   BorderLayout.WEST);
            row.add(info,  BorderLayout.CENTER);
            row.add(avail, BorderLayout.EAST);

            JSeparator sep = new JSeparator();
            sep.setForeground(Theme.SEPARATOR);
            sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));

            panel.add(row);
            panel.add(sep);
        }
        panel.revalidate();
        panel.repaint();
    }

    // ── Recent Lending Card ───────────────────────────────────────────────────

    private JPanel buildRecentLendingCard() {
        UIUtils.RoundedCard card = new UIUtils.RoundedCard(12);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(16, 16, 16, 16));

        JLabel heading = new JLabel("Active Loans");
        heading.setFont(Theme.FONT_SUBHEAD);
        heading.setForeground(Theme.TEXT_PRIMARY);

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(Theme.CARD_BG);

        populateRecentLending(listPanel);

        JScrollPane sp = new JScrollPane(listPanel);
        sp.setBorder(null);
        sp.getViewport().setBackground(Theme.CARD_BG);

        card.add(heading, BorderLayout.NORTH);
        card.add(sp,      BorderLayout.CENTER);
        return card;
    }

    private void populateRecentLending(JPanel panel) {
        panel.removeAll();
        List<LendingRecord> active = manager.getActiveLending();
        if (active.isEmpty()) {
            JLabel empty = UIUtils.subLabel("No active loans at the moment.");
            empty.setBorder(new EmptyBorder(10, 0, 0, 0));
            panel.add(empty);
        }
        for (LendingRecord r : active) {
            Book book = manager.findById(r.getBookId());
            String title = book == null ? r.getBookId() : book.getTitle();

            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setBackground(Theme.CARD_BG);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
            row.setBorder(new EmptyBorder(6, 0, 6, 0));

            JPanel info = new JPanel(new BorderLayout(0, 2));
            info.setBackground(Theme.CARD_BG);
            JLabel titleLbl = new JLabel(truncate(title, 28));
            titleLbl.setFont(Theme.FONT_BODY);
            titleLbl.setForeground(Theme.TEXT_PRIMARY);
            JLabel borrower = new JLabel("→ " + r.getBorrowerName() + "  |  Due: " + r.getDueDateText());
            borrower.setFont(Theme.FONT_SMALL);
            borrower.setForeground(Theme.TEXT_SECONDARY);
            info.add(titleLbl, BorderLayout.NORTH);
            info.add(borrower, BorderLayout.CENTER);

            boolean overdue = r.statusText().contains("Overdue");
            JLabel status = UIUtils.badge(overdue ? "Overdue" : "Active",
                    overdue ? Theme.DANGER_LIGHT  : Theme.SUCCESS_LIGHT,
                    overdue ? Theme.DANGER.darker() : Theme.SUCCESS.darker());

            row.add(info,   BorderLayout.CENTER);
            row.add(status, BorderLayout.EAST);

            JSeparator sep = new JSeparator();
            sep.setForeground(Theme.SEPARATOR);
            sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));

            panel.add(row);
            panel.add(sep);
        }
        panel.revalidate();
        panel.repaint();
    }

    // ── Quick Actions Card ────────────────────────────────────────────────────

    private JPanel buildQuickActionsCard() {
        UIUtils.RoundedCard card = new UIUtils.RoundedCard(12);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(16, 16, 16, 16));

        JLabel heading = new JLabel("Quick Statistics");
        heading.setFont(Theme.FONT_SUBHEAD);
        heading.setForeground(Theme.TEXT_PRIMARY);

        JPanel row = new JPanel(new GridLayout(1, 4, 14, 0));
        row.setBackground(Theme.CARD_BG);

        addMiniStat(row, "Genres",    String.valueOf(manager.countByGenre().size()),    Theme.PURPLE);
        addMiniStat(row, "Languages", String.valueOf(manager.countByLanguage().size()), Theme.ACCENT);
        addMiniStat(row, "With PDFs", String.valueOf(manager.getBooksWithPdf().size()), new Color(0x06b6d4));
        addMiniStat(row, "Owners",    String.valueOf(manager.countByOwner().size()),    Theme.WARNING);

        card.add(heading, BorderLayout.NORTH);
        card.add(row,     BorderLayout.CENTER);
        return card;
    }

    private void addMiniStat(JPanel parent, String label, String value, Color color) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(Theme.CARD_BG);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(color, 1),
            new EmptyBorder(12, 14, 12, 14)));

        JLabel val = new JLabel(value);
        val.setFont(Theme.FONT_HEADING);
        val.setForeground(color);

        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_SMALL);
        lbl.setForeground(Theme.TEXT_MUTED);

        p.add(val, BorderLayout.CENTER);
        p.add(lbl, BorderLayout.SOUTH);
        parent.add(p);
    }

    // ── Refresh ───────────────────────────────────────────────────────────────

    public void refresh() {
        updateStats();
        // Repopulate recent panels
        Component[] comps = ((JScrollPane)((UIUtils.RoundedCard)recentBooksPanel).getComponent(1))
                .getViewport().getComponents();
        if (comps.length > 0 && comps[0] instanceof JPanel)
            populateRecentBooks((JPanel) comps[0]);

        Component[] lcomps = ((JScrollPane)((UIUtils.RoundedCard)recentLendingPanel).getComponent(1))
                .getViewport().getComponents();
        if (lcomps.length > 0 && lcomps[0] instanceof JPanel)
            populateRecentLending((JPanel) lcomps[0]);

        repaint();
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }
}
