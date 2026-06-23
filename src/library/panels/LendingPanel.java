package library.panels;

import library.models.Book;
import library.models.LendingRecord;
import library.models.Person;
import library.services.LibraryManager;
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
 * Lending management panel.
 * Three tabs: Active Loans · Returned Books · Lend/Return Form.
 */
public class LendingPanel extends JPanel {

    private final LibraryManager manager;
    private final Person user;
    private final Frame ownerFrame;
    private final Path booksFile;

    private JTable activeTable, returnedTable;
    private DefaultTableModel activeModel, returnedModel;

    public LendingPanel(LibraryManager manager, Person user, Frame ownerFrame, Path booksFile) {
        this.manager    = manager;
        this.user       = user;
        this.ownerFrame = ownerFrame;
        this.booksFile  = booksFile;
        setLayout(new BorderLayout());
        setBackground(Theme.CONTENT_BG);
        buildUI();
    }

    // ── Build ─────────────────────────────────────────────────────────────────

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(24, 28, 24, 28));
        root.add(UIUtils.pageHeader("Lending", "Track book loans and returns"), BorderLayout.NORTH);
        root.add(buildContent(), BorderLayout.CENTER);

        JScrollPane scroll = new JScrollPane(root);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.CONTENT_BG);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel buildContent() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setOpaque(false);

        // Form card at top
        if (user.canBorrowBooks()) {
            p.add(buildFormCard(), BorderLayout.NORTH);
        }

        // Tabs for active / returned
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.FONT_BODY);
        tabs.setBackground(Theme.CARD_BG);

        tabs.addTab("Active Loans (" + manager.getActiveLending().size() + ")", buildActiveTab());
        tabs.addTab("Returned Books",   buildReturnedTab());

        p.add(tabs, BorderLayout.CENTER);
        return p;
    }

    // ── Lend/Return Form ──────────────────────────────────────────────────────

    private JPanel buildFormCard() {
        UIUtils.RoundedCard card = new UIUtils.RoundedCard(12);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(18, 18, 18, 18));

        JLabel heading = new JLabel("Lend or Return a Book");
        heading.setFont(Theme.FONT_SUBHEAD);
        heading.setForeground(Theme.TEXT_PRIMARY);

        JPanel formRow = new JPanel(new GridLayout(1, 3, 14, 0));
        formRow.setOpaque(false);

        JTextField bookIdField   = makeFormField(formRow, "Book ID", "e.g. B_1");
        JTextField borrowerField = makeFormField(formRow, "Borrower Name", "Full name");
        JTextField dueDateField  = makeFormField(formRow, "Due Date", "yyyy-mm-dd  (blank = 14 days)");

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setOpaque(false);

        JButton lendBtn = UIUtils.successButton("Lend Book");
        lendBtn.addActionListener(e -> {
            String id       = bookIdField.getText().trim();
            String borrower = borrowerField.getText().trim();
            String dueTxt   = dueDateField.getText().trim();
            if (id.isBlank() || borrower.isBlank()) {
                JOptionPane.showMessageDialog(this, "Book ID and borrower name are required.");
                return;
            }
            LocalDate due;
            try {
                due = dueTxt.isBlank() ? LocalDate.now().plusDays(14) : LocalDate.parse(dueTxt);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid date. Use yyyy-mm-dd."); return;
            }
            try {
                manager.lendBook(id, borrower, LocalDate.now(), due);
                autoSave();
                refresh();
                bookIdField.setText(""); borrowerField.setText(""); dueDateField.setText("");
                JOptionPane.showMessageDialog(this, "Book lent successfully.", "Done", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton returnBtn = UIUtils.warningButton("Return Book");
        returnBtn.addActionListener(e -> {
            String id = bookIdField.getText().trim();
            if (id.isBlank()) {
                // Auto-fill from selected active table row
                int row = activeTable.getSelectedRow();
                if (row >= 0) {
                    int model = activeTable.convertRowIndexToModel(row);
                    id = String.valueOf(activeModel.getValueAt(model, 0));
                    bookIdField.setText(id);
                }
            }
            if (id.isBlank()) { JOptionPane.showMessageDialog(this, "Enter or select a Book ID."); return; }
            try {
                manager.returnBook(id, LocalDate.now());
                autoSave();
                refresh();
                bookIdField.setText(""); borrowerField.setText(""); dueDateField.setText("");
                JOptionPane.showMessageDialog(this, "Book returned successfully.", "Done", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        // Click on active row → fill book ID
        if (activeTable != null) {
            activeTable.getSelectionModel().addListSelectionListener(ev -> {
                int row = activeTable.getSelectedRow();
                if (row >= 0 && !ev.getValueIsAdjusting()) {
                    int m = activeTable.convertRowIndexToModel(row);
                    bookIdField.setText(String.valueOf(activeModel.getValueAt(m, 0)));
                    borrowerField.setText(String.valueOf(activeModel.getValueAt(m, 2)));
                }
            });
        }

        btnRow.add(lendBtn);
        btnRow.add(returnBtn);

        card.add(heading, BorderLayout.NORTH);
        card.add(formRow, BorderLayout.CENTER);
        card.add(btnRow,  BorderLayout.SOUTH);
        return card;
    }

    private JTextField makeFormField(JPanel parent, String label, String hint) {
        JPanel cell = new JPanel(new BorderLayout(0, 4));
        cell.setOpaque(false);
        JLabel l = UIUtils.fieldLabel(label);
        JTextField tf = UIUtils.textField(hint);
        cell.add(l,  BorderLayout.NORTH);
        cell.add(tf, BorderLayout.CENTER);
        parent.add(cell);
        return tf;
    }

    // ── Active Tab ────────────────────────────────────────────────────────────

    private JPanel buildActiveTab() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Theme.CONTENT_BG);
        p.setBorder(new EmptyBorder(12, 0, 0, 0));

        activeModel = new DefaultTableModel() {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        activeTable = new JTable(activeModel);
        UIUtils.styleTable(activeTable);

        // Custom renderer to highlight overdue rows
        activeTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                    boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                if (!sel) {
                    int modelRow = t.convertRowIndexToModel(row);
                    String status = String.valueOf(activeModel.getValueAt(modelRow, 5));
                    if (status.contains("Overdue")) {
                        setBackground(Theme.DANGER_LIGHT);
                        setForeground(Theme.DANGER.darker());
                    } else {
                        setBackground(row % 2 == 0 ? Theme.CARD_BG : Theme.TABLE_ROW_ALT);
                        setForeground(Theme.TEXT_PRIMARY);
                    }
                } else {
                    setBackground(Theme.ACCENT_LIGHT);
                    setForeground(Theme.ACCENT.darker());
                }
                setBorder(new EmptyBorder(0, 12, 0, 12));
                return this;
            }
        });

        populateActive();
        p.add(UIUtils.scrollTable(activeTable), BorderLayout.CENTER);
        return p;
    }

    private void populateActive() {
        activeModel.setRowCount(0);
        activeModel.setColumnCount(0);
        for (String c : new String[]{"Book ID","Title","Borrower","Borrow Date","Due Date","Status"})
            activeModel.addColumn(c);

        for (LendingRecord r : manager.getActiveLending()) {
            Book book = manager.findById(r.getBookId());
            String title = book == null ? r.getBookId() : book.getTitle();
            activeModel.addRow(new Object[]{
                r.getBookId(), title, r.getBorrowerName(),
                r.getBorrowDateText(), r.getDueDateText(), r.statusText()
            });
        }
        UIUtils.autoFitColumns(activeTable);
    }

    // ── Returned Tab ──────────────────────────────────────────────────────────

    private JPanel buildReturnedTab() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Theme.CONTENT_BG);
        p.setBorder(new EmptyBorder(12, 0, 0, 0));

        returnedModel = new DefaultTableModel() {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        returnedTable = new JTable(returnedModel);
        UIUtils.styleTable(returnedTable);

        populateReturned();
        p.add(UIUtils.scrollTable(returnedTable), BorderLayout.CENTER);
        return p;
    }

    private void populateReturned() {
        returnedModel.setRowCount(0);
        returnedModel.setColumnCount(0);
        for (String c : new String[]{"Book ID","Title","Borrower","Borrow Date","Due Date","Return Status"})
            returnedModel.addColumn(c);

        for (LendingRecord r : manager.getReturnedLending()) {
            Book book = manager.findById(r.getBookId());
            String title = book == null ? r.getBookId() : book.getTitle();
            returnedModel.addRow(new Object[]{
                r.getBookId(), title, r.getBorrowerName(),
                r.getBorrowDateText(), r.getDueDateText(), r.statusText()
            });
        }
        UIUtils.autoFitColumns(returnedTable);
    }

    // ── Refresh ───────────────────────────────────────────────────────────────

    public void refresh() {
        if (activeModel   != null) populateActive();
        if (returnedModel != null) populateReturned();
        repaint();
    }

    private void autoSave() {
        try { manager.saveToFile(booksFile); }
        catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Auto-save failed:\n" + ex.getMessage(), "Warning", JOptionPane.WARNING_MESSAGE);
        }
    }
}
