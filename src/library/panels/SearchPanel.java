package library.panels;

import library.models.Book;
import library.models.Person;
import library.services.LibraryManager;
import library.utils.Theme;
import library.utils.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Advanced search panel with multiple simultaneous filters.
 * Results update live as the user types.
 */
public class SearchPanel extends JPanel {

    private final LibraryManager manager;
    private final Person user;

    private JTextField searchField;
    private JComboBox<String> genreBox, languageBox, statusBox, availBox, ownerBox, sortBox;
    private JTable resultTable;
    private DefaultTableModel resultModel;
    private JLabel resultCount;

    public SearchPanel(LibraryManager manager, Person user) {
        this.manager = manager;
        this.user    = user;
        setLayout(new BorderLayout());
        setBackground(Theme.CONTENT_BG);
        buildUI();
    }

    // ── Build ─────────────────────────────────────────────────────────────────

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(24, 28, 24, 28));

        root.add(UIUtils.pageHeader("Search", "Find books using any combination of filters"), BorderLayout.NORTH);
        root.add(buildContent(), BorderLayout.CENTER);

        JScrollPane scroll = new JScrollPane(root);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.CONTENT_BG);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel buildContent() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setOpaque(false);
        p.add(buildFiltersCard(), BorderLayout.NORTH);
        p.add(buildResultsCard(), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildFiltersCard() {
        UIUtils.RoundedCard card = new UIUtils.RoundedCard(12);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(18, 18, 18, 18));

        JLabel heading = new JLabel("Search Filters");
        heading.setFont(Theme.FONT_SUBHEAD);
        heading.setForeground(Theme.TEXT_PRIMARY);

        // ─ Search field ─
        searchField = UIUtils.textField("Search by title, author, ID, genre, location…");
        searchField.setPreferredSize(new Dimension(0, 40));
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e)  { applyFilters(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e)  { applyFilters(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { applyFilters(); }
        });

        // ─ Filter combos (2 rows × 3 cols) ─
        JPanel filterGrid = new JPanel(new GridLayout(2, 3, 14, 10));
        filterGrid.setOpaque(false);

        genreBox    = addFilter(filterGrid, "Genre",          manager.uniqueValues("genre"));
        languageBox = addFilter(filterGrid, "Language",       manager.uniqueValues("language"));
        statusBox   = addFilter(filterGrid, "Reading Status", manager.uniqueValues("status"));
        availBox    = addFilter(filterGrid, "Availability",   List.of("Available", "Lent Out"));
        ownerBox    = addFilter(filterGrid, "Owner",          manager.uniqueValues("owner"));
        sortBox     = addFilter(filterGrid, "Sort By",        List.of("ID", "Title", "Author", "Language", "Genre", "Price", "Status"));

        // ─ Action buttons ─
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setOpaque(false);

        JButton applyBtn = UIUtils.primaryButton("Apply Filters");
        applyBtn.addActionListener(e -> applyFilters());

        JButton resetBtn = UIUtils.secondaryButton("Reset");
        resetBtn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.INPUT_BORDER), new EmptyBorder(7, 14, 7, 14)));
        resetBtn.addActionListener(e -> resetFilters());

        JButton exportBtn = UIUtils.secondaryButton("Export TSV");
        exportBtn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.INPUT_BORDER), new EmptyBorder(7, 14, 7, 14)));
        exportBtn.addActionListener(e -> exportResults());

        btnRow.add(applyBtn);
        btnRow.add(resetBtn);
        btnRow.add(exportBtn);

        card.add(heading,    BorderLayout.NORTH);
        card.add(searchField,BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 10));
        bottom.setOpaque(false);
        bottom.add(filterGrid, BorderLayout.CENTER);
        bottom.add(btnRow,     BorderLayout.SOUTH);
        card.add(bottom, BorderLayout.SOUTH);

        return card;
    }

    private JComboBox<String> addFilter(JPanel parent, String labelText, List<String> options) {
        JPanel cell = new JPanel(new BorderLayout(0, 4));
        cell.setOpaque(false);

        JLabel lbl = UIUtils.fieldLabel(labelText);
        String[] items = new String[options.size() + 1];
        items[0] = "All";
        for (int i = 0; i < options.size(); i++) items[i + 1] = options.get(i);
        JComboBox<String> box = UIUtils.comboBox(items);
        box.addActionListener(e -> applyFilters());

        cell.add(lbl, BorderLayout.NORTH);
        cell.add(box, BorderLayout.CENTER);
        parent.add(cell);
        return box;
    }

    private JPanel buildResultsCard() {
        UIUtils.RoundedCard card = new UIUtils.RoundedCard(12);
        card.setLayout(new BorderLayout());

        resultModel = new DefaultTableModel() {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        resultTable = new JTable(resultModel);
        UIUtils.styleTable(resultTable);

        resultCount = new JLabel("  Showing all books");
        resultCount.setFont(Theme.FONT_SMALL);
        resultCount.setForeground(Theme.TEXT_MUTED);
        resultCount.setBorder(new EmptyBorder(6, 14, 6, 14));

        card.add(UIUtils.scrollTable(resultTable), BorderLayout.CENTER);
        card.add(resultCount, BorderLayout.SOUTH);
        return card;
    }

    // ── Filter Logic ──────────────────────────────────────────────────────────

    private void applyFilters() {
        String q    = searchField.getText().trim();
        String genre= sel(genreBox);
        String lang = sel(languageBox);
        String stat = sel(statusBox);
        String avail= sel(availBox);
        String owner= sel(ownerBox);
        String sort = sel(sortBox);
        if (sort.equals("All")) sort = "ID";

        List<Book> results = manager.searchAndFilter(q, genre, lang, stat, avail, owner, null, sort);

        resultModel.setRowCount(0);
        resultModel.setColumnCount(0);
        for (String col : user.tableColumns()) resultModel.addColumn(col);
        for (Book b : results) resultModel.addRow(user.bookToRow(b));
        UIUtils.autoFitColumns(resultTable);

        int n = results.size();
        resultCount.setText("  " + n + " book" + (n == 1 ? "" : "s") + " found");
    }

    private void resetFilters() {
        searchField.setText("");
        genreBox.setSelectedIndex(0);
        languageBox.setSelectedIndex(0);
        statusBox.setSelectedIndex(0);
        availBox.setSelectedIndex(0);
        ownerBox.setSelectedIndex(0);
        sortBox.setSelectedIndex(0);
        applyFilters();
    }

    private void exportResults() {
        try {
            List<String> lines = new ArrayList<>();
            // Header
            StringBuilder hdr = new StringBuilder();
            for (int c = 0; c < resultModel.getColumnCount(); c++) {
                if (c > 0) hdr.append("\t");
                hdr.append(resultModel.getColumnName(c));
            }
            lines.add(hdr.toString());
            // Rows
            for (int r = 0; r < resultModel.getRowCount(); r++) {
                StringBuilder row = new StringBuilder();
                for (int c = 0; c < resultModel.getColumnCount(); c++) {
                    if (c > 0) row.append("\t");
                    row.append(resultModel.getValueAt(r, c));
                }
                lines.add(row.toString());
            }
            Files.write(Paths.get("search_results.tsv"), lines, StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(this, "Exported to search_results.tsv",
                    "Export Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ── Refresh ───────────────────────────────────────────────────────────────

    public void refresh() {
        // Reload combo options in case books changed
        reloadCombo(genreBox,    manager.uniqueValues("genre"));
        reloadCombo(languageBox, manager.uniqueValues("language"));
        reloadCombo(statusBox,   manager.uniqueValues("status"));
        reloadCombo(ownerBox,    manager.uniqueValues("owner"));
        applyFilters();
    }

    private void reloadCombo(JComboBox<String> box, List<String> options) {
        String current = (String) box.getSelectedItem();
        box.removeAllItems();
        box.addItem("All");
        options.forEach(box::addItem);
        if (current != null) box.setSelectedItem(current);
    }

    private String sel(JComboBox<String> box) {
        if (box == null || box.getSelectedItem() == null) return "All";
        String s = (String) box.getSelectedItem();
        return s.equals("All") ? null : s;
    }
}
