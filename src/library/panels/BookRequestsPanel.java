package library.panels;

import library.models.Book;
import library.models.BookRequest;
import library.models.BookRequest.Type;
import library.models.Person;
import library.services.LibraryManager;
import library.services.RequestService;
import library.utils.Theme;
import library.utils.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Book Requests panel.
 * Admin: sees all pending requests, approves or declines.
 * Family / Guest: submits new requests, views their own history.
 */
public class BookRequestsPanel extends JPanel {

    private final LibraryManager  manager;
    private final RequestService  requests;
    private final Person          user;
    private final String          username;
    private final Path            booksFile;

    private JTable            table;
    private DefaultTableModel tableModel;
    private JLabel            countLabel;

    public BookRequestsPanel(LibraryManager manager, RequestService requests,
                             Person user, String username, Path booksFile) {
        this.manager  = manager;
        this.requests = requests;
        this.user     = user;
        this.username = username;
        this.booksFile= booksFile;
        setLayout(new BorderLayout());
        setBackground(Theme.CONTENT_BG);
        buildUI();
    }

    // ── Build ─────────────────────────────────────────────────────────────────

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(24, 28, 24, 28));

        boolean isAdmin = user.canEditBooks();
        root.add(UIUtils.pageHeader("Book Requests",
            isAdmin ? "Review and action pending borrow requests from family and guests"
                    : "Request a book to borrow or access its PDF"),
            BorderLayout.NORTH);

        root.add(buildContent(isAdmin), BorderLayout.CENTER);

        JScrollPane scroll = new JScrollPane(root);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.CONTENT_BG);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel buildContent(boolean isAdmin) {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);

        // Submit form (non-admin users)
        if (!isAdmin) {
            p.add(buildSubmitCard(), BorderLayout.NORTH);
        }

        // Admin action toolbar
        if (isAdmin) {
            p.add(buildAdminToolbar(), BorderLayout.NORTH);
        }

        // Requests table
        UIUtils.RoundedCard tableCard = new UIUtils.RoundedCard(12);
        tableCard.setLayout(new BorderLayout());

        tableModel = new DefaultTableModel() {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        UIUtils.styleTable(table);
        table.setRowHeight(40);

        // Colour code rows by status
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                    boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                if (!sel) {
                    int m = t.convertRowIndexToModel(row);
                    String status = String.valueOf(tableModel.getValueAt(m, 5));
                    if (status.equals("Pending")) {
                        setBackground(Theme.WARNING_LIGHT);
                        setForeground(Theme.TEXT_PRIMARY);
                    } else if (status.equals("Approved")) {
                        setBackground(Theme.SUCCESS_LIGHT);
                        setForeground(Theme.TEXT_PRIMARY);
                    } else if (status.equals("Declined")) {
                        setBackground(Theme.DANGER_LIGHT);
                        setForeground(Theme.TEXT_MUTED);
                    } else {
                        setBackground(row % 2 == 0 ? Theme.CARD_BG : Theme.TABLE_ROW_ALT);
                        setForeground(Theme.TEXT_PRIMARY);
                    }
                }
                setBorder(new EmptyBorder(0, 12, 0, 12));
                return this;
            }
        });

        countLabel = new JLabel("  ");
        countLabel.setFont(Theme.FONT_SMALL);
        countLabel.setForeground(Theme.TEXT_MUTED);
        countLabel.setBorder(new EmptyBorder(6, 14, 6, 14));

        tableCard.add(UIUtils.scrollTable(table), BorderLayout.CENTER);
        tableCard.add(countLabel, BorderLayout.SOUTH);
        p.add(tableCard, BorderLayout.CENTER);
        return p;
    }

    // ── Submit Card (non-admin) ───────────────────────────────────────────────

    private JPanel buildSubmitCard() {
        UIUtils.RoundedCard card = new UIUtils.RoundedCard(12);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(18, 18, 18, 18));

        JLabel heading = new JLabel("Submit a Book Request");
        heading.setFont(Theme.FONT_SUBHEAD);
        heading.setForeground(Theme.TEXT_PRIMARY);

        JPanel formRow = new JPanel(new GridLayout(1, 2, 14, 0));
        formRow.setOpaque(false);

        // Book ID field
        JPanel idCell = new JPanel(new BorderLayout(0, 4));
        idCell.setOpaque(false);
        idCell.add(UIUtils.fieldLabel("Book ID"), BorderLayout.NORTH);
        JTextField idField = UIUtils.textField("e.g. B_1, B_42");
        idCell.add(idField, BorderLayout.CENTER);

        // Request type
        JPanel typeCell = new JPanel(new BorderLayout(0, 4));
        typeCell.setOpaque(false);
        typeCell.add(UIUtils.fieldLabel("Request Type"), BorderLayout.NORTH);
        JComboBox<String> typeBox = UIUtils.comboBox(
            new String[]{"Borrow the physical book", "Access PDF on Google Drive"});
        typeCell.add(typeBox, BorderLayout.CENTER);

        formRow.add(idCell);
        formRow.add(typeCell);

        // Status label
        JLabel statusLbl = new JLabel(" ");
        statusLbl.setFont(Theme.FONT_SMALL);

        // Buttons
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setOpaque(false);

        JButton submitBtn = UIUtils.primaryButton("Submit Request");
        submitBtn.addActionListener(e -> {
            String id = idField.getText().trim();
            if (id.isBlank()) {
                statusLbl.setForeground(Theme.DANGER);
                statusLbl.setText("Enter a Book ID.");
                return;
            }
            Book book = manager.findById(id);
            if (book == null) {
                statusLbl.setForeground(Theme.DANGER);
                statusLbl.setText("Book ID not found in the library.");
                return;
            }

            Type type = typeBox.getSelectedIndex() == 0 ? Type.BORROW : Type.PDF_ACCESS;

            if (type == Type.PDF_ACCESS && !book.hasDriveLink()) {
                statusLbl.setForeground(Theme.DANGER);
                statusLbl.setText("This book has no Drive PDF link set by admin.");
                return;
            }
            if (type == Type.BORROW && !book.isAvailable()) {
                statusLbl.setForeground(Theme.WARNING);
                statusLbl.setText("This book is currently lent out. You can still request it.");
            }

            requests.submit(book.getId(), book.getTitle(), username, user.getName(), type);
            idField.setText("");
            statusLbl.setForeground(Theme.SUCCESS);
            statusLbl.setText("✓ Request submitted for \"" + book.getTitle()
                    + "\". Admin will review shortly.");
            refresh();
        });

        // If PDF access + has Drive link → open it directly
        JButton openDriveBtn = buildDriveBtn("  ☁  Open Drive PDF Now");
        openDriveBtn.addActionListener(e -> {
            String id = idField.getText().trim();
            if (id.isBlank()) {
                statusLbl.setForeground(Theme.DANGER);
                statusLbl.setText("Enter a Book ID to open its Drive PDF.");
                return;
            }
            Book book = manager.findById(id);
            if (book == null) {
                statusLbl.setForeground(Theme.DANGER);
                statusLbl.setText("Book not found.");
                return;
            }
            if (!book.hasDriveLink()) {
                statusLbl.setForeground(Theme.DANGER);
                statusLbl.setText("No Drive link for this book. Submit a request instead.");
                return;
            }
            try {
                java.awt.Desktop.getDesktop().browse(new java.net.URI(book.getPdfDriveUrl()));
            } catch (Exception ex) {
                statusLbl.setForeground(Theme.DANGER);
                statusLbl.setText("Cannot open browser: " + ex.getMessage());
            }
        });

        btnRow.add(submitBtn);
        btnRow.add(openDriveBtn);

        card.add(heading,   BorderLayout.NORTH);
        card.add(formRow,   BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.setOpaque(false);
        bottom.add(btnRow,    BorderLayout.NORTH);
        bottom.add(statusLbl, BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    // ── Admin Toolbar ─────────────────────────────────────────────────────────

    private JPanel buildAdminToolbar() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);

        JButton approveBtn = UIUtils.successButton("✓  Approve");
        approveBtn.addActionListener(e -> actionRequest(true));

        JButton declineBtn = UIUtils.dangerButton("✕  Decline");
        declineBtn.addActionListener(e -> actionRequest(false));

        JButton refreshBtn = UIUtils.secondaryButton("Refresh");
        refreshBtn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.INPUT_BORDER), new EmptyBorder(7, 14, 7, 14)));
        refreshBtn.addActionListener(e -> refresh());

        toolbar.add(approveBtn);
        toolbar.add(declineBtn);
        toolbar.add(Box.createHorizontalStrut(12));
        toolbar.add(refreshBtn);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(toolbar, BorderLayout.WEST);
        return wrapper;
    }

    private void actionRequest(boolean approve) {
        BookRequest req = selectedRequest();
        if (req == null) {
            JOptionPane.showMessageDialog(this, "Select a request first."); return;
        }
        if (!req.isPending()) {
            JOptionPane.showMessageDialog(this,
                "This request is already " + req.getStatusLabel() + "."); return;
        }

        String action = approve ? "Approve" : "Decline";
        String note = JOptionPane.showInputDialog(this,
            action + " request from " + req.getRequesterName()
            + " for \"" + req.getBookTitle() + "\".\n\nOptional note to user:",
            action + " Request", JOptionPane.QUESTION_MESSAGE);
        if (note == null) return; // cancelled

        if (approve) {
            requests.approve(req.getId(), note);

            // Auto-lend if it's a BORROW request
            if (req.getType() == Type.BORROW) {
                Book book = manager.findById(req.getBookId());
                if (book != null && book.isAvailable()) {
                    try {
                        manager.lendBook(book.getId(), req.getRequesterName(),
                            LocalDate.now(), LocalDate.now().plusDays(14));
                        manager.saveToFile(booksFile);
                        JOptionPane.showMessageDialog(this,
                            "Request approved and book lent to "
                            + req.getRequesterName() + " automatically.",
                            "Done", JOptionPane.INFORMATION_MESSAGE);
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this,
                            "Approved but could not auto-lend: " + ex.getMessage(),
                            "Warning", JOptionPane.WARNING_MESSAGE);
                    }
                } else {
                    JOptionPane.showMessageDialog(this,
                        "Request approved. Book is currently unavailable — lend it manually when returned.",
                        "Approved", JOptionPane.INFORMATION_MESSAGE);
                }
            } else {
                // PDF access — open Drive link for them
                Book book = manager.findById(req.getBookId());
                if (book != null && book.hasDriveLink()) {
                    int open = JOptionPane.showConfirmDialog(this,
                        "Request approved.\nOpen the Drive PDF now to share the link?",
                        "Open Drive?", JOptionPane.YES_NO_OPTION);
                    if (open == JOptionPane.YES_OPTION) {
                        try {
                            java.awt.Desktop.getDesktop()
                                .browse(new java.net.URI(book.getPdfDriveUrl()));
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(this,
                                "Drive link:\n" + book.getPdfDriveUrl());
                        }
                    }
                } else {
                    JOptionPane.showMessageDialog(this,
                        "Request approved. Share the Drive PDF link with "
                        + req.getRequesterName() + " manually.",
                        "Approved", JOptionPane.INFORMATION_MESSAGE);
                }
            }
        } else {
            requests.decline(req.getId(), note);
            JOptionPane.showMessageDialog(this,
                "Request declined. " + req.getRequesterName() + " will see the updated status.",
                "Declined", JOptionPane.INFORMATION_MESSAGE);
        }
        refresh();
    }

    // ── Table ─────────────────────────────────────────────────────────────────

    public void refresh() {
        if (tableModel == null) return;
        tableModel.setRowCount(0);
        tableModel.setColumnCount(0);
        for (String c : new String[]{"ID", "Book Title", "Requested By", "Type", "Date", "Status", "Admin Note"})
            tableModel.addColumn(c);

        List<BookRequest> list = user.canEditBooks()
                ? requests.getAll()
                : requests.getByUser(username);

        // Sort: Pending first
        list.sort((a, b) -> {
            if (a.isPending() == b.isPending()) return b.getRequestDate().compareTo(a.getRequestDate());
            return a.isPending() ? -1 : 1;
        });

        for (BookRequest r : list) {
            tableModel.addRow(new Object[]{
                r.getId(), r.getBookTitle(), r.getRequesterName(),
                r.getTypeLabel(), r.getRequestDate().toString(),
                r.getStatusLabel(), r.getAdminNote()
            });
        }

        table.getColumnModel().getColumn(0).setPreferredWidth(70);
        table.getColumnModel().getColumn(1).setPreferredWidth(220);
        table.getColumnModel().getColumn(2).setPreferredWidth(140);
        table.getColumnModel().getColumn(3).setPreferredWidth(130);
        table.getColumnModel().getColumn(4).setPreferredWidth(100);
        table.getColumnModel().getColumn(5).setPreferredWidth(90);
        table.getColumnModel().getColumn(6).setPreferredWidth(180);

        int pending = requests.pendingCount();
        countLabel.setText("  " + list.size() + " request" + (list.size() == 1 ? "" : "s")
                + (pending > 0 ? "  •  " + pending + " pending ⚠" : "  •  All actioned ✓"));
    }

    private BookRequest selectedRequest() {
        int view = table.getSelectedRow();
        if (view < 0) return null;
        int model = table.convertRowIndexToModel(view);
        String id = String.valueOf(tableModel.getValueAt(model, 0));
        return requests.getAll().stream()
            .filter(r -> r.getId().equals(id))
            .findFirst().orElse(null);
    }

    private JButton buildDriveBtn(String text) {
        JButton btn = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = new Color(0x1a73e8);
                g2.setColor(getModel().isPressed() ? base.darker()
                           : getModel().isRollover() ? base.brighter() : base);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(Theme.FONT_BODY);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setBorder(new EmptyBorder(9, 16, 9, 16));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public int getPendingCount() { return requests.pendingCount(); }
}
