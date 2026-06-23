package library.panels;

import library.dialogs.AddBookDialog;
import library.dialogs.BookDetailsDialog;
import library.models.Book;
import library.models.LendingRecord;
import library.models.Person;
import library.services.LibraryManager;
import library.utils.Theme;
import library.utils.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Library management panel: shows all books in a sortable table.
 * Supports Add / Edit / Remove / Lend / Return from toolbar and context menu.
 */
public class LibraryPanel extends JPanel {

    private final LibraryManager manager;
    private final Person user;
    private final Frame ownerFrame;
    private final Path booksFile;

    private JTable table;
    private DefaultTableModel tableModel;
    private JComboBox<String> sortBox;
    private JTextField quickSearch;
    private JLabel countLabel;

    private static final String[] SORT_OPTIONS = {
        "ID", "Title", "Author", "Language", "Genre", "Price", "Status"
    };

    public LibraryPanel(LibraryManager manager, Person user, Frame ownerFrame, Path booksFile) {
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
        JPanel wrapper = new JPanel(new BorderLayout(0, 16));
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(24, 28, 24, 28));

        wrapper.add(UIUtils.pageHeader("Library", "Manage your complete book collection"), BorderLayout.NORTH);
        wrapper.add(buildToolbar(), BorderLayout.CENTER);

        // Table card
        UIUtils.RoundedCard tableCard = new UIUtils.RoundedCard(12);
        tableCard.setLayout(new BorderLayout());

        tableModel = new DefaultTableModel() {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        UIUtils.styleTable(table);

        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) viewSelectedBook();
            }
            @Override public void mousePressed(MouseEvent e) {
                if (e.isPopupTrigger()) showContextMenu(e);
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (e.isPopupTrigger()) showContextMenu(e);
            }
        });

        tableCard.add(UIUtils.scrollTable(table), BorderLayout.CENTER);

        // Count bar below table
        countLabel = new JLabel(" ");
        countLabel.setFont(Theme.FONT_SMALL);
        countLabel.setForeground(Theme.TEXT_MUTED);
        countLabel.setBorder(new EmptyBorder(6, 12, 6, 12));
        tableCard.add(countLabel, BorderLayout.SOUTH);

        JPanel tableWrapper = new JPanel(new BorderLayout());
        tableWrapper.setOpaque(false);
        tableWrapper.setBorder(new EmptyBorder(0, 0, 0, 0));
        tableWrapper.add(tableCard, BorderLayout.CENTER);

        wrapper.add(tableWrapper, BorderLayout.SOUTH);

        // Fix layout weights with a BorderLayout root
        JPanel root = new JPanel(new BorderLayout());
        root.setOpaque(false);
        root.add(wrapper, BorderLayout.NORTH);

        // Main scroll
        JPanel full = new JPanel(new BorderLayout());
        full.setOpaque(false);
        full.setBorder(new EmptyBorder(24, 28, 24, 28));
        full.add(UIUtils.pageHeader("Library", "Manage your complete book collection"), BorderLayout.NORTH);
        full.add(buildTableArea(), BorderLayout.CENTER);

        JScrollPane scroll = new JScrollPane(full);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.CONTENT_BG);
        add(scroll, BorderLayout.CENTER);

        refresh();
    }

    private JPanel buildTableArea() {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);
        p.add(buildToolbar(), BorderLayout.NORTH);

        UIUtils.RoundedCard tableCard = new UIUtils.RoundedCard(12);
        tableCard.setLayout(new BorderLayout());

        tableModel = new DefaultTableModel() {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        UIUtils.styleTable(table);
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) viewSelectedBook();
            }
            @Override public void mousePressed(MouseEvent e)  { if (e.isPopupTrigger()) showContextMenu(e); }
            @Override public void mouseReleased(MouseEvent e) { if (e.isPopupTrigger()) showContextMenu(e); }
        });

        countLabel = new JLabel(" ");
        countLabel.setFont(Theme.FONT_SMALL);
        countLabel.setForeground(Theme.TEXT_MUTED);
        countLabel.setBorder(new EmptyBorder(6, 14, 6, 14));

        tableCard.add(UIUtils.scrollTable(table), BorderLayout.CENTER);
        tableCard.add(countLabel, BorderLayout.SOUTH);
        p.add(tableCard, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(0, 0, 0, 0));

        // Left: action buttons
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);

        if (user.canEditBooks()) {
            JButton addBtn = UIUtils.primaryButton("+ Add Book");
            addBtn.addActionListener(e -> addBook());
            left.add(addBtn);

            JButton editBtn = UIUtils.secondaryButton("Edit");
            editBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.INPUT_BORDER),
                new EmptyBorder(7, 14, 7, 14)));
            editBtn.addActionListener(e -> editSelectedBook());
            left.add(editBtn);

            JButton removeBtn = UIUtils.dangerButton("Remove");
            removeBtn.addActionListener(e -> removeSelectedBook());
            left.add(removeBtn);
        }

        if (user.canBorrowBooks()) {
            JButton lendBtn = UIUtils.successButton("Lend");
            lendBtn.addActionListener(e -> lendSelectedBook());
            left.add(lendBtn);

            JButton returnBtn = UIUtils.warningButton("Return");
            returnBtn.addActionListener(e -> returnSelectedBook());
            left.add(returnBtn);
        }

        // Non-admin users can submit a borrow request
        if (!user.canEditBooks()) {
            JButton requestBtn = UIUtils.primaryButton("  \u2709  Request Book");
            requestBtn.addActionListener(e -> requestSelectedBook());
            left.add(requestBtn);
        }

        // Right: search + sort
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        quickSearch = UIUtils.textField("Quick search…");
        quickSearch.setPreferredSize(new Dimension(220, 36));
        quickSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e)  { refreshTable(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e)  { refreshTable(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { refreshTable(); }
        });

        JLabel sortLabel = UIUtils.subLabel("Sort:");
        sortBox = UIUtils.comboBox(SORT_OPTIONS);
        sortBox.setPreferredSize(new Dimension(130, 36));
        sortBox.addActionListener(e -> refreshTable());

        right.add(quickSearch);
        right.add(sortLabel);
        right.add(sortBox);

        bar.add(left,  BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    private void addBook() {
        AddBookDialog dlg = new AddBookDialog(ownerFrame, null, manager.nextBookId());
        dlg.setVisible(true);
        Book result = dlg.getResult();
        if (result != null) {
            try {
                manager.addBook(result);
                autoSave();
                refresh();
                JOptionPane.showMessageDialog(this, "Book added successfully.", "Added", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                error("Could not add book", ex);
            }
        }
    }

    private void editSelectedBook() {
        Book book = selectedBook();
        if (book == null) { JOptionPane.showMessageDialog(this, "Select a book first."); return; }
        AddBookDialog dlg = new AddBookDialog(ownerFrame, book, manager.nextBookId());
        dlg.setVisible(true);
        Book result = dlg.getResult();
        if (result != null) {
            try {
                manager.updateBook(result);
                autoSave();
                refresh();
            } catch (Exception ex) { error("Could not update book", ex); }
        }
    }

    private void viewSelectedBook() {
        Book book = selectedBook();
        if (book == null) return;
        BookDetailsDialog dlg = new BookDetailsDialog(ownerFrame, book,
                user.canEditBooks(), user.canBorrowBooks());
        dlg.setVisible(true);
        switch (dlg.getSelectedAction()) {
            case EDIT   -> editSelectedBook();
            case LEND   -> lendSelectedBook();
            case RETURN -> returnSelectedBook();
            default     -> {}
        }
    }

    private void removeSelectedBook() {
        Book book = selectedBook();
        if (book == null) { JOptionPane.showMessageDialog(this, "Select a book first."); return; }
        if (!book.isAvailable()) {
            JOptionPane.showMessageDialog(this, "Cannot remove a book that is currently lent out.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this,
            "Remove \"" + book.getTitle() + "\"?\nThis cannot be undone.",
            "Confirm Remove", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok == JOptionPane.YES_OPTION) {
            try { manager.removeBook(book.getId()); autoSave(); refresh(); }
            catch (Exception ex) { error("Could not remove book", ex); }
        }
    }

    private void lendSelectedBook() {
        Book book = selectedBook();
        if (book == null) { JOptionPane.showMessageDialog(this, "Select a book first."); return; }
        if (!book.isAvailable()) {
            JOptionPane.showMessageDialog(this, "This book is already lent to: " + book.getBorrowedBy(), "Not Available", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String borrower = JOptionPane.showInputDialog(this, "Enter borrower's name:", "Lend Book", JOptionPane.QUESTION_MESSAGE);
        if (borrower == null || borrower.isBlank()) return;
        String dueTxt = JOptionPane.showInputDialog(this, "Due date (yyyy-mm-dd, leave blank for 14 days):", "Due Date", JOptionPane.QUESTION_MESSAGE);
        LocalDate due;
        try {
            due = (dueTxt == null || dueTxt.isBlank()) ? LocalDate.now().plusDays(14) : LocalDate.parse(dueTxt.trim());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Invalid date format. Use yyyy-mm-dd.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try { manager.lendBook(book.getId(), borrower.trim(), LocalDate.now(), due); autoSave(); refresh(); }
        catch (Exception ex) { error("Could not lend book", ex); }
    }

    private void returnSelectedBook() {
        Book book = selectedBook();
        if (book == null) { JOptionPane.showMessageDialog(this, "Select a book first."); return; }
        if (book.isAvailable()) {
            JOptionPane.showMessageDialog(this, "This book is not currently lent out.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this,
            "Mark \"" + book.getTitle() + "\" as returned\nfrom " + book.getBorrowedBy() + "?",
            "Return Book", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) {
            try { manager.returnBook(book.getId(), LocalDate.now()); autoSave(); refresh(); }
            catch (Exception ex) { error("Could not return book", ex); }
        }
    }

    private void requestSelectedBook() {
        Book book = selectedBook();
        if (book == null) { JOptionPane.showMessageDialog(this, "Select a book first."); return; }

        String[] options = {"Borrow the physical book", "Access PDF on Google Drive"};
        int choice = JOptionPane.showOptionDialog(this,
            "What would you like to request for:\n\"" + book.getTitle() + "\"?",
            "Request Book", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
            null, options, options[0]);
        if (choice < 0) return;

        boolean wantsPdf = (choice == 1);
        if (wantsPdf && !book.hasDriveLink()) {
            int cont = JOptionPane.showConfirmDialog(this,
                "This book has no Drive PDF link set yet.\n" +
                "Submit request anyway so Admin can set it up?",
                "No Drive Link", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (cont != JOptionPane.YES_OPTION) return;
        }

        // Navigate to requests panel to submit
        JOptionPane.showMessageDialog(this,
            "Go to Book Requests in the sidebar\nand enter Book ID: " + book.getId()
            + "\n\nOr use the Request Book form there.",
            "Request via Requests Panel", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showContextMenu(MouseEvent e) {
        int row = table.rowAtPoint(e.getPoint());
        if (row >= 0) table.setRowSelectionInterval(row, row);

        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(Theme.CARD_BG);

        JMenuItem view = new JMenuItem("View Details");
        view.setFont(Theme.FONT_BODY);
        view.addActionListener(ev -> viewSelectedBook());
        menu.add(view);

        if (user.canEditBooks()) {
            JMenuItem edit = new JMenuItem("Edit Book");
            edit.setFont(Theme.FONT_BODY);
            edit.addActionListener(ev -> editSelectedBook());
            menu.add(edit);

            JMenuItem remove = new JMenuItem("Remove Book");
            remove.setFont(Theme.FONT_BODY);
            remove.setForeground(Theme.DANGER);
            remove.addActionListener(ev -> removeSelectedBook());
            menu.addSeparator();
            menu.add(remove);
        }

        if (user.canBorrowBooks()) {
            menu.addSeparator();
            JMenuItem lend = new JMenuItem("Lend Book");
            lend.setFont(Theme.FONT_BODY);
            lend.addActionListener(ev -> lendSelectedBook());
            menu.add(lend);

            JMenuItem ret = new JMenuItem("Return Book");
            ret.setFont(Theme.FONT_BODY);
            ret.addActionListener(ev -> returnSelectedBook());
            menu.add(ret);
        }

        menu.show(table, e.getX(), e.getY());
    }

    // ── Table ─────────────────────────────────────────────────────────────────

    public void refresh() { refreshTable(); }

    private void refreshTable() {
        if (tableModel == null) return;
        String q = quickSearch != null ? quickSearch.getText().trim() : "";
        String sort = sortBox != null ? (String) sortBox.getSelectedItem() : "ID";

        List<Book> books = manager.searchAndFilter(q, null, null, null, null, null, null, sort);

        tableModel.setRowCount(0);
        tableModel.setColumnCount(0);
        for (String col : user.tableColumns()) tableModel.addColumn(col);
        for (Book b : books) tableModel.addRow(user.bookToRow(b));

        UIUtils.autoFitColumns(table);

        if (countLabel != null) {
            countLabel.setText("  " + books.size() + " book" + (books.size() == 1 ? "" : "s"));
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Book selectedBook() {
        int view = table.getSelectedRow();
        if (view < 0) return null;
        int model = table.convertRowIndexToModel(view);
        if (model < 0 || tableModel.getColumnCount() == 0) return null;
        String id = String.valueOf(tableModel.getValueAt(model, 0));
        return manager.findById(id);
    }

    private void autoSave() {
        try { manager.saveToFile(booksFile); }
        catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Auto-save failed:\n" + ex.getMessage(),
                "Warning", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void error(String msg, Exception ex) {
        JOptionPane.showMessageDialog(this, msg + "\n\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}
