package library.ui;

import library.dialogs.LoginDialog;
import library.models.Person;
import library.panels.*;
import library.services.AuthService;
import library.services.LibraryManager;
import library.services.RequestService;
import library.services.ReviewService;
import library.utils.FileUtil;
import library.utils.Theme;
import library.utils.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Main application window.
 * Layout: [Sidebar 220px] | [Header 54px + Content]
 * Sidebar is role-aware: Users panel only for Admin, Requests badge shows pending count.
 * Includes local Reviews & Comments and update settings.
 */
public class MainFrame extends JFrame {

    // ── Data ──────────────────────────────────────────────────────────────────
    private final LibraryManager  manager;
    private final AuthService     auth;
    private final RequestService  requests;
    private final ReviewService   reviews;
    private final Person          user;
    private final String          username;
    private final Path            booksFile = FileUtil.BOOKS_FILE;
    private final Runnable         dataRefreshListener = this::refreshAllPanels;
    private final Runnable         themeListener = this::applyTheme;

    // ── UI ────────────────────────────────────────────────────────────────────
    private final CardLayout cardLayout = new CardLayout();
    private       JPanel     contentCards;
    private       SidebarPanel sidebar;
    private       JLabel      headerTitle;

    // ── Panels ────────────────────────────────────────────────────────────────
    private DashboardPanel      dashPanel;
    private LibraryPanel        libraryPanel;
    private DigitalBooksPanel   digitalPanel;
    private SearchPanel         searchPanel;
    private LendingPanel        lendingPanel;
    private StatisticsPanel     statsPanel;
    private ReportsPanel        reportsPanel;
    private BookRequestsPanel   requestsPanel;
    private ReviewsPanel        reviewsPanel;
    private UserManagementPanel usersPanel;
    private SettingsPanel       settingsPanel;

    public MainFrame(LibraryManager manager, AuthService auth,
                     RequestService requests, ReviewService reviews,
                     Person user, String username) {
        this.manager  = manager;
        this.auth     = auth;
        this.requests = requests;
        this.reviews  = reviews;
        this.user     = user;
        this.username = username;

        setTitle("نفیس اللہ کتب خانہ  —  Home Library");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1300, 820);
        setMinimumSize(new Dimension(960, 640));
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { confirmExit(); }
        });

        buildUI();
        manager.addChangeListener(dataRefreshListener);
        navigate("dashboard");
        setVisible(true);
    }

    // ── Build ─────────────────────────────────────────────────────────────────

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.CONTENT_BG);
        setContentPane(root);

        sidebar = new SidebarPanel(this, user, username);
        root.add(sidebar, BorderLayout.WEST);

        JPanel rightSide = new JPanel(new BorderLayout());
        rightSide.setBackground(Theme.CONTENT_BG);
        rightSide.add(buildHeader(), BorderLayout.NORTH);
        rightSide.add(buildContent(), BorderLayout.CENTER);
        root.add(rightSide, BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(Theme.HEADER_BG);
        header.setPreferredSize(new Dimension(0, 54));
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.SEPARATOR),
            new EmptyBorder(0, 24, 0, 20)));

        headerTitle = new JLabel("Dashboard");
        headerTitle.setFont(Theme.FONT_SUBHEAD);
        headerTitle.setForeground(Theme.TEXT_PRIMARY);

        JPanel userChip = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        userChip.setOpaque(false);

        JLabel userLabel = new JLabel(user.getName());
        userLabel.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        userLabel.setForeground(Theme.TEXT_SECONDARY);

        JLabel roleLabel = UIUtils.badge(user.roleName(), Theme.ACCENT_LIGHT, Theme.ACCENT.darker());

        JButton logoutBtn = UIUtils.iconButton("Logout", "Return to login screen");
        logoutBtn.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        logoutBtn.setForeground(Theme.DANGER);
        logoutBtn.addActionListener(e -> handleLogout());

        userChip.add(userLabel);
        userChip.add(roleLabel);
        userChip.add(Box.createHorizontalStrut(8));
        userChip.add(logoutBtn);

        header.add(headerTitle, BorderLayout.WEST);
        header.add(userChip,   BorderLayout.EAST);
        return header;
    }

    private JPanel buildContent() {
        contentCards = new JPanel(cardLayout);
        contentCards.setBackground(Theme.CONTENT_BG);

        dashPanel     = new DashboardPanel(manager, user);
        libraryPanel  = new LibraryPanel(manager, user, this, booksFile);
        digitalPanel  = new DigitalBooksPanel(manager, user, booksFile);
        searchPanel   = new SearchPanel(manager, user);
        lendingPanel  = new LendingPanel(manager, user, this, booksFile);
        statsPanel    = new StatisticsPanel(manager, user);
        reportsPanel  = new ReportsPanel(manager, user);
        requestsPanel = new BookRequestsPanel(manager, requests, user, username, booksFile);
        reviewsPanel   = new ReviewsPanel(reviews, user, username);
        settingsPanel = new SettingsPanel(manager, auth, username, booksFile, this::applyTheme);

        contentCards.add(dashPanel,    "dashboard");
        contentCards.add(libraryPanel, "library");
        contentCards.add(digitalPanel, "digital");
        contentCards.add(searchPanel,  "search");
        contentCards.add(lendingPanel, "lending");
        contentCards.add(statsPanel,   "statistics");
        contentCards.add(reportsPanel, "reports");
        contentCards.add(requestsPanel,"requests");
        contentCards.add(reviewsPanel,  "reviews");
        contentCards.add(settingsPanel,"settings");

        if (user.canEditBooks()) {
            usersPanel = new UserManagementPanel(auth, username, this);
            contentCards.add(usersPanel, "users");
        }

        Theme.addChangeListener(themeListener);
        return contentCards;
    }

    // ── Navigation ────────────────────────────────────────────────────────────

    public void navigate(String key) {
        cardLayout.show(contentCards, key);
        headerTitle.setText(sectionLabel(key));
        refreshPanel(key);
        sidebar.setSelected(key);
        sidebar.repaint(); // redraw badge
    }

    public void refreshAllPanels() {
        if (dashPanel != null) dashPanel.refresh();
        if (libraryPanel != null) libraryPanel.refresh();
        if (digitalPanel != null) digitalPanel.refresh();
        if (searchPanel != null) searchPanel.refresh();
        if (lendingPanel != null) lendingPanel.refresh();
        if (statsPanel != null) statsPanel.refresh();
        if (reportsPanel != null) reportsPanel.refresh();
        if (requestsPanel != null) requestsPanel.refresh();
        if (reviewsPanel != null) reviewsPanel.refresh();
        if (settingsPanel != null) settingsPanel.refresh();
        if (usersPanel != null) usersPanel.refresh();
        if (sidebar != null) sidebar.repaint();
    }

    private void refreshPanel(String key) {
        switch (key) {
            case "dashboard"  -> dashPanel.refresh();
            case "library"    -> libraryPanel.refresh();
            case "digital"    -> digitalPanel.refresh();
            case "search"     -> searchPanel.refresh();
            case "lending"    -> lendingPanel.refresh();
            case "statistics" -> statsPanel.refresh();
            case "reports"    -> reportsPanel.refresh();
            case "requests"   -> requestsPanel.refresh();
            case "reviews"    -> reviewsPanel.refresh();
            case "settings"   -> settingsPanel.refresh();
            case "users"      -> { if (usersPanel != null) usersPanel.refresh(); }
        }
    }

    public int pendingRequestCount() { return requests.pendingCount(); }

    // ── Theme ─────────────────────────────────────────────────────────────────

    private void applyTheme() {
        SwingUtilities.invokeLater(() -> SwingUtilities.updateComponentTreeUI(this));
    }

    private void handleLogout() {
        int ok = JOptionPane.showConfirmDialog(this,
            "Log out and return to the sign-in screen?",
            "Logout", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (ok == JOptionPane.YES_OPTION) {
            try { manager.saveToFile(booksFile); } catch (Exception ignored) {}
            manager.removeChangeListener(dataRefreshListener);
            Theme.removeChangeListener(themeListener);
            dispose();
            SwingUtilities.invokeLater(() -> {
                LoginDialog login = new LoginDialog(null, auth);
                login.setVisible(true);
                if (!login.isLoggedIn()) {
                    System.exit(0);
                    return;
                }
                new MainFrame(manager, auth, requests, reviews,
                    login.getUser(), login.getUsername());
            });
        }
    }

    // ── Exit ──────────────────────────────────────────────────────────────────

    public void confirmExit() {
        int ok = JOptionPane.showConfirmDialog(this,
            "Save and exit the Library?",
            "Exit", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (ok == JOptionPane.YES_OPTION) {
            try { manager.saveToFile(booksFile); } catch (Exception ignored) {}
            manager.removeChangeListener(dataRefreshListener);
            Theme.removeChangeListener(themeListener);
            dispose();
            System.exit(0);
        }
    }

    private String sectionLabel(String key) {
        return switch (key) {
            case "dashboard"  -> "Dashboard";
            case "library"    -> "Library";
            case "digital"    -> "Digital Books";
            case "search"     -> "Search";
            case "lending"    -> "Lending";
            case "statistics" -> "Statistics";
            case "reports"    -> "Reports";
            case "requests"   -> "Book Requests";
            case "reviews"    -> "Reviews & Comments";
            case "users"      -> "User Management";
            case "settings"   -> "Settings";
            default           -> key;
        };
    }

    // ══════════════════════════════════════════════════════════════════════════
    // SidebarPanel — role-aware navigation with badge support
    // ══════════════════════════════════════════════════════════════════════════

    static class SidebarPanel extends JPanel {

        private static final int WIDTH  = 220;
        private static final int LOGO_H = 76;
        private static final int ITEM_H = 46;

        // Nav item descriptor
        record NavItem(String key, String label, boolean adminOnly) {}

        private static final NavItem[] ALL_ITEMS = {
            new NavItem("dashboard",  "Dashboard",      false),
            new NavItem("library",    "Library",         false),
            new NavItem("digital",    "Digital Books",   false),
            new NavItem("search",     "Search",          false),
            new NavItem("lending",    "Lending",         false),
            new NavItem("statistics", "Statistics",      false),
            new NavItem("reports",    "Reports",         false),
            new NavItem("requests",   "Book Requests",   false),
            new NavItem("reviews",    "Reviews",         false),
            new NavItem("users",      "Users",           true),   // Admin only
            new NavItem("settings",   "Settings",        false),
        };

        private final MainFrame   frame;
        private final Person      user;
        private final String      username;
        private final List<NavItem> visibleItems = new ArrayList<>();

        private String selectedKey = "dashboard";
        private int    hoverIdx    = -1;

        SidebarPanel(MainFrame frame, Person user, String username) {
            this.frame    = frame;
            this.user     = user;
            this.username = username;

            // Filter items by role
            for (NavItem item : ALL_ITEMS) {
                if (!item.adminOnly() || user.canEditBooks()) {
                    visibleItems.add(item);
                }
            }

            setPreferredSize(new Dimension(WIDTH, 0));
            setOpaque(true);
            setBackground(Theme.SIDEBAR_BG);

            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e)  { handleClick(e.getY()); }
                @Override public void mouseExited(MouseEvent e)   { hoverIdx = -1; repaint(); }
            });
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override public void mouseMoved(MouseEvent e)    { handleHover(e.getY()); }
            });
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        void setSelected(String key) { selectedKey = key; repaint(); }

        private void handleClick(int y) {
            int idx = itemAt(y);
            if (idx >= 0) {
                selectedKey = visibleItems.get(idx).key();
                frame.navigate(selectedKey);
                repaint();
            }
            if (y > getHeight() - 52) frame.confirmExit();
        }

        private void handleHover(int y) {
            int idx = itemAt(y);
            if (idx != hoverIdx) { hoverIdx = idx; repaint(); }
        }

        private int itemAt(int y) {
            int rel = y - LOGO_H - 12;
            if (rel < 0) return -1;
            int idx = rel / ITEM_H;
            return (idx < visibleItems.size()) ? idx : -1;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = setup(g);

            g2.setColor(Theme.SIDEBAR_BG);
            g2.fillRect(0, 0, getWidth(), getHeight());

            paintLogo(g2);

            int navTop = LOGO_H + 12;
            for (int i = 0; i < visibleItems.size(); i++) {
                paintItem(g2, i, navTop + i * ITEM_H);
            }

            paintUserInfo(g2);
            g2.dispose();
        }

        private void paintLogo(Graphics2D g2) {
            int bx = 18, by = 16, bw = 10, bh = 32;
            g2.setColor(Theme.ACCENT);          g2.fillRoundRect(bx,      by,     bw, bh,     3, 3);
            g2.setColor(new Color(0x8b5cf6));   g2.fillRoundRect(bx + 12, by + 4, bw, bh - 4, 3, 3);
            g2.setColor(Theme.SUCCESS);         g2.fillRoundRect(bx + 24, by + 2, bw, bh - 2, 3, 3);

            g2.setFont(Theme.FONT_BODY.deriveFont(Font.BOLD));
            g2.setColor(Color.WHITE);
            g2.drawString("\u0646\u0641\u06CC\u0633 \u0627\u0644\u0644\u06C1", 56, 32);
            g2.setFont(Theme.FONT_SMALL);
            g2.setColor(Theme.SIDEBAR_TEXT);
            g2.drawString("Home Library", 56, 48);

            g2.setColor(new Color(255, 255, 255, 18));
            g2.drawLine(16, LOGO_H + 4, getWidth() - 16, LOGO_H + 4);
        }

        private void paintItem(Graphics2D g2, int idx, int y) {
            NavItem item = visibleItems.get(idx);
            boolean sel   = item.key().equals(selectedKey);
            boolean hover = idx == hoverIdx;
            int w = getWidth();

            if (sel) {
                g2.setColor(new Color(59, 130, 246, 35));
                g2.fillRoundRect(10, y + 4, w - 20, ITEM_H - 8, 8, 8);
                g2.setColor(Theme.ACCENT);
                g2.fillRoundRect(0, y + 11, 3, ITEM_H - 22, 3, 3);
            } else if (hover) {
                g2.setColor(new Color(255, 255, 255, 12));
                g2.fillRoundRect(10, y + 4, w - 20, ITEM_H - 8, 8, 8);
            }

            // Icon
            Color iconColor = sel ? Theme.ACCENT : Theme.SIDEBAR_TEXT;
            paintIcon(g2, item.key(), 32, y + ITEM_H / 2, iconColor);

            // Label
            g2.setFont(sel ? Theme.FONT_NAV_ACT : Theme.FONT_NAV);
            g2.setColor(sel ? Color.WHITE : Theme.SIDEBAR_TEXT);
            g2.drawString(item.label(), 54, y + ITEM_H / 2 + 5);

            // Badge for pending requests
            if (item.key().equals("requests")) {
                int count = frame.pendingRequestCount();
                if (count > 0) {
                    String badge = count > 99 ? "99+" : String.valueOf(count);
                    FontMetrics fm = g2.getFontMetrics(Theme.FONT_SMALL.deriveFont(Font.BOLD));
                    int bw2 = fm.stringWidth(badge) + 12;
                    int bh2 = 18;
                    int bx2 = w - bw2 - 14;
                    int by2 = y + (ITEM_H - bh2) / 2;
                    g2.setColor(Theme.DANGER);
                    g2.fillRoundRect(bx2, by2, bw2, bh2, bh2, bh2);
                    g2.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
                    g2.setColor(Color.WHITE);
                    g2.drawString(badge, bx2 + 6, by2 + bh2 - 4);
                }
            }
        }

        private void paintIcon(Graphics2D g2, String key, int cx, int cy, Color c) {
            g2.setColor(c);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int s = 8;
            switch (key) {
                case "dashboard" -> {
                    g2.drawRoundRect(cx-s, cy-s,   s-1, s-1, 2, 2);
                    g2.drawRoundRect(cx+1, cy-s,   s-1, s-1, 2, 2);
                    g2.drawRoundRect(cx-s, cy+1,   s-1, s-1, 2, 2);
                    g2.drawRoundRect(cx+1, cy+1,   s-1, s-1, 2, 2);
                }
                case "library" -> {
                    g2.drawRoundRect(cx-s, cy-s+3, s*2, s*2-3, 2, 2);
                    g2.drawLine(cx-s+4, cy-s+3, cx-s+4, cy+s);
                }
                case "digital" -> {
                    g2.drawRoundRect(cx-s+1, cy-s, s*2-2, s*2, 2, 2);
                    g2.drawLine(cx-s+4, cy-3, cx+s-4, cy-3);
                    g2.drawLine(cx-s+4, cy+1, cx+s-4, cy+1);
                    g2.drawLine(cx-s+4, cy+5, cx+2,   cy+5);
                }
                case "search" -> {
                    g2.drawOval(cx-s, cy-s, s*2-3, s*2-3);
                    g2.drawLine(cx+s-4, cy+s-4, cx+s, cy+s);
                }
                case "lending" -> {
                    g2.drawOval(cx-s, cy-s, 7, 7);
                    g2.drawArc(cx-s-2, cy-1, 11, 8, 0, -180);
                    g2.drawLine(cx+2, cy, cx+s, cy);
                    g2.drawLine(cx+s-3, cy-3, cx+s, cy);
                    g2.drawLine(cx+s-3, cy+3, cx+s, cy);
                }
                case "statistics" -> {
                    g2.drawLine(cx-s, cy-s, cx-s, cy+s);
                    g2.drawLine(cx-s, cy+s, cx+s, cy+s);
                    g2.fillRoundRect(cx-s+2, cy-1,    4, s+1, 1, 1);
                    g2.fillRoundRect(cx-s+8, cy-s+2,  4, s*2-2, 1, 1);
                    g2.fillRoundRect(cx-s+14,cy+2,    4, s-2, 1, 1);
                }
                case "reports" -> {
                    g2.drawRoundRect(cx-s+2, cy-s, s*2-4, s*2, 2, 2);
                    g2.drawLine(cx-s+5, cy-3, cx+s-5, cy-3);
                    g2.drawLine(cx-s+5, cy+1, cx+s-5, cy+1);
                    g2.drawLine(cx-s+5, cy+5, cx+2,   cy+5);
                }
                case "requests" -> {
                    // Speech bubble with arrow
                    g2.drawRoundRect(cx-s, cy-s, s*2, s+8, 4, 4);
                    g2.drawLine(cx-3, cy+2, cx-6, cy+s);
                    g2.drawLine(cx+1, cy+2, cx-3, cy+s);
                    g2.drawLine(cx-s+3, cy-3, cx+s-3, cy-3);
                    g2.drawLine(cx-s+3, cy+1, cx+s-5, cy+1);
                }
                case "reviews" -> {
                    g2.drawRoundRect(cx-s+1, cy-s+1, s*2-2, s+7, 5, 5);
                    g2.drawLine(cx-3, cy+3, cx-6, cy+s);
                    g2.drawLine(cx+1, cy+3, cx-3, cy+s);
                    g2.drawLine(cx-s+3, cy-2, cx+s-3, cy-2);
                    g2.drawLine(cx-s+3, cy+2, cx+s-5, cy+2);
                    g2.drawLine(cx-s+1, cy+s+1, cx-s+5, cy+s+4);
                }
                case "users" -> {
                    // Two people
                    g2.drawOval(cx-s, cy-s, 8, 8);
                    g2.drawArc(cx-s-2, cy-1, 12, 8, 0, -180);
                    g2.drawOval(cx+1,  cy-s+1, 7, 7);
                    g2.drawArc(cx,     cy+1,  10, 7, 0, -180);
                }
                case "settings" -> {
                    g2.drawOval(cx-4, cy-4, 8, 8);
                    for (int a = 0; a < 360; a += 45) {
                        double rad = Math.toRadians(a);
                        g2.drawLine(cx + (int)(5*Math.cos(rad)), cy + (int)(5*Math.sin(rad)),
                                    cx + (int)(8*Math.cos(rad)), cy + (int)(8*Math.sin(rad)));
                    }
                }
            }
        }

        private void paintUserInfo(Graphics2D g2) {
            int y = getHeight() - 52;
            g2.setColor(new Color(255, 255, 255, 18));
            g2.drawLine(16, y, getWidth() - 16, y);

            g2.setColor(Theme.ACCENT);
            g2.fillOval(16, y + 11, 28, 28);
            g2.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
            g2.setColor(Color.WHITE);
            char ini = username.toUpperCase().charAt(0);
            g2.drawString(String.valueOf(ini), 25, y + 30);

            g2.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
            g2.setColor(Color.WHITE);
            String name = user.getName();
            g2.drawString(name.length() > 16 ? name.substring(0, 16) + "\u2026" : name, 52, y + 22);
            g2.setFont(Theme.FONT_SMALL);
            g2.setColor(Theme.SIDEBAR_TEXT);
            g2.drawString(user.roleName(), 52, y + 36);
        }

        private Graphics2D setup(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,     RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            return g2;
        }
    }
}
