package library.panels;

import library.models.Book;
import library.models.Person;
import library.services.LibraryManager;
import library.utils.FileUtil;
import library.utils.Theme;
import library.utils.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.List;

/**
 * Digital Books panel.
 * Each book can have a local PDF (offline) AND a Google Drive link (share individually).
 * Double-click a row to open whichever is available.
 */
public class DigitalBooksPanel extends JPanel {

    private final LibraryManager manager;
    private final Person         user;
    private final Path           booksFile;

    private JTable           table;
    private DefaultTableModel tableModel;
    private JLabel           countLabel;

    // Column indices in the table
    private static final int COL_ID         = 0;
    private static final int COL_TITLE      = 1;
    private static final int COL_AUTHOR     = 2;
    private static final int COL_LOCAL_PDF  = 3;
    private static final int COL_DRIVE_LINK = 4;
    private static final int COL_STATUS     = 5;

    public DigitalBooksPanel(LibraryManager manager, Person user, Path booksFile) {
        this.manager   = manager;
        this.user      = user;
        this.booksFile = booksFile;
        setLayout(new BorderLayout());
        setBackground(Theme.CONTENT_BG);
        buildUI();
    }

    // ── Build ─────────────────────────────────────────────────────────────────

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(24, 28, 24, 28));

        root.add(UIUtils.pageHeader("Digital Books",
                "Manage local PDFs and Google Drive links for individual sharing"), BorderLayout.NORTH);
        root.add(buildContent(), BorderLayout.CENTER);

        JScrollPane scroll = new JScrollPane(root);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.CONTENT_BG);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel buildContent() {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);

        // ── Legend card ──
        p.add(buildLegendCard(), BorderLayout.NORTH);

        // ── Toolbar ──
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(4, 0, 4, 0));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);

        // Local PDF buttons
        if (user.canEditBooks()) {
            JButton uploadBtn = UIUtils.primaryButton("Upload Local PDF");
            uploadBtn.addActionListener(e -> uploadPdf());
            left.add(uploadBtn);

            JButton removeLocalBtn = UIUtils.dangerButton("Remove Local PDF");
            removeLocalBtn.addActionListener(e -> removeLocalPdf());
            left.add(removeLocalBtn);
        }

        JButton openLocalBtn = UIUtils.successButton("Open Local PDF");
        openLocalBtn.addActionListener(e -> openLocalPdf());
        left.add(openLocalBtn);

        // Separator visual
        left.add(Box.createHorizontalStrut(6));
        JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
        sep.setPreferredSize(new Dimension(1, 28));
        sep.setForeground(Theme.SEPARATOR);
        left.add(sep);
        left.add(Box.createHorizontalStrut(6));

        // Drive buttons
        if (user.canEditBooks()) {
            JButton setDriveBtn = buildDriveButton("  ☁  Set Drive Link");
            setDriveBtn.addActionListener(e -> setDriveLink());
            left.add(setDriveBtn);

            JButton clearDriveBtn = UIUtils.iconButton("✕ Clear Drive Link", "Remove Drive link");
            clearDriveBtn.addActionListener(e -> clearDriveLink());
            left.add(clearDriveBtn);
        }

        JButton openDriveBtn = buildDriveButton("  ☁  Open from Drive");
        openDriveBtn.addActionListener(e -> openDriveLink());
        left.add(openDriveBtn);

        toolbar.add(left, BorderLayout.WEST);
        p.add(toolbar, BorderLayout.CENTER);

        // ── Table ──
        UIUtils.RoundedCard tableCard = new UIUtils.RoundedCard(12);
        tableCard.setLayout(new BorderLayout());

        tableModel = new DefaultTableModel() {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        UIUtils.styleTable(table);

        // Custom renderer to colour Drive/PDF cells
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                    boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                if (!sel) {
                    setBackground(row % 2 == 0 ? Theme.CARD_BG : Theme.TABLE_ROW_ALT);
                    String text = val == null ? "" : val.toString();
                    if (col == COL_DRIVE_LINK) {
                        if (text.startsWith("✔")) {
                            setForeground(new Color(0x1a73e8)); // Google blue
                        } else {
                            setForeground(Theme.TEXT_MUTED);
                        }
                    } else if (col == COL_LOCAL_PDF) {
                        setForeground(text.startsWith("✔") ? Theme.SUCCESS : Theme.TEXT_MUTED);
                    } else {
                        setForeground(Theme.TEXT_PRIMARY);
                    }
                }
                setBorder(new EmptyBorder(0, 12, 0, 12));
                return this;
            }
        });

        // Double-click: open Drive link if available, else local PDF
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) openBestAvailable();
            }
        });

        countLabel = new JLabel("  ");
        countLabel.setFont(Theme.FONT_SMALL);
        countLabel.setForeground(Theme.TEXT_MUTED);
        countLabel.setBorder(new EmptyBorder(6, 14, 6, 14));

        tableCard.add(UIUtils.scrollTable(table), BorderLayout.CENTER);
        tableCard.add(countLabel, BorderLayout.SOUTH);
        p.add(tableCard, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildLegendCard() {
        UIUtils.RoundedCard card = new UIUtils.RoundedCard(10);
        card.setLayout(new FlowLayout(FlowLayout.LEFT, 20, 10));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

        card.add(legendItem("✔ Local PDF", Theme.SUCCESS,
                "Stored on this PC — opens offline"));
        card.add(legendItem("✔ Drive Link", new Color(0x1a73e8),
                "Google Drive link — opens in browser, anyone can access"));
        card.add(legendItem("—  Not linked", Theme.TEXT_MUTED,
                "No PDF or Drive link set"));

        return card;
    }

    private JPanel legendItem(String label, Color color, String tooltip) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        p.setOpaque(false);
        JLabel dot = new JLabel("●");
        dot.setFont(Theme.FONT_SMALL);
        dot.setForeground(color);
        JLabel txt = new JLabel(label);
        txt.setFont(Theme.FONT_SMALL);
        txt.setForeground(Theme.TEXT_SECONDARY);
        txt.setToolTipText(tooltip);
        p.add(dot);
        p.add(txt);
        return p;
    }

    // ── Local PDF Actions ─────────────────────────────────────────────────────

    private void uploadPdf() {
        Book book = selectedBook();
        if (book == null) { JOptionPane.showMessageDialog(this, "Select a book first."); return; }

        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Choose PDF for: " + book.getTitle());
        fc.setFileFilter(new FileNameExtensionFilter("PDF files (*.pdf)", "pdf"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        try {
            String saved = FileUtil.savePdf(fc.getSelectedFile());
            book.setPdfPath(saved);
            manager.updateBook(book);
            autoSave();
            refresh();
            JOptionPane.showMessageDialog(this,
                "Local PDF uploaded and linked to \"" + book.getTitle() + "\".",
                "Done", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                "Could not save PDF:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void removeLocalPdf() {
        Book book = selectedBook();
        if (book == null) { JOptionPane.showMessageDialog(this, "Select a book first."); return; }
        if (!book.hasPdf()) {
            JOptionPane.showMessageDialog(this, "This book has no local PDF."); return;
        }
        int ok = JOptionPane.showConfirmDialog(this,
            "Remove local PDF link from \"" + book.getTitle() + "\"?\n(File itself will not be deleted.)",
            "Confirm", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) {
            book.setPdfPath("");
            try { manager.updateBook(book); autoSave(); refresh(); }
            catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage()); }
        }
    }

    private void openLocalPdf() {
        Book book = selectedBook();
        if (book == null) { JOptionPane.showMessageDialog(this, "Select a book first."); return; }
        if (!book.hasPdf()) {
            JOptionPane.showMessageDialog(this,
                "No local PDF linked.\nUse 'Upload Local PDF' or set a Drive link.");
            return;
        }
        try { FileUtil.openFile(book.getPdfPath()); }
        catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                "Cannot open PDF:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ── Drive Link Actions ────────────────────────────────────────────────────

    private void setDriveLink() {
        Book book = selectedBook();
        if (book == null) { JOptionPane.showMessageDialog(this, "Select a book first."); return; }

        // Instructions panel
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(Theme.CARD_BG);

        JPanel steps = new JPanel(new BorderLayout());
        steps.setBackground(new Color(0xe8f0fe));
        steps.setBorder(new EmptyBorder(10, 14, 10, 14));
        JLabel stepsLbl = new JLabel(
            "<html><b style='color:#1a73e8;'>How to get the link from Google Drive:</b><br><br>" +
            "1. Upload the PDF to your Google Drive<br>" +
            "2. Right-click the PDF &rarr; <b>Share</b><br>" +
            "3. Set access to <b>Anyone with the link</b><br>" +
            "4. Click <b>Copy link</b><br>" +
            "5. Paste the copied link below</html>");
        stepsLbl.setFont(Theme.FONT_SMALL);
        steps.add(stepsLbl, BorderLayout.CENTER);

        JTextField linkField = UIUtils.textField("https://drive.google.com/file/d/...");
        linkField.setPreferredSize(new Dimension(480, 38));
        if (book.hasDriveLink()) linkField.setText(book.getPdfDriveUrl());

        panel.add(steps,     BorderLayout.NORTH);
        panel.add(Box.createVerticalStrut(8), BorderLayout.CENTER);
        panel.add(linkField, BorderLayout.SOUTH);

        int result = JOptionPane.showConfirmDialog(this, panel,
            "Set Google Drive Link — " + book.getTitle(),
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) return;

        String url = linkField.getText().trim();
        if (url.isBlank()) {
            JOptionPane.showMessageDialog(this, "No link entered."); return;
        }
        if (!url.startsWith("http")) {
            JOptionPane.showMessageDialog(this,
                "Invalid link. It should start with https://", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        book.setPdfDriveUrl(url);
        try { manager.updateBook(book); autoSave(); refresh();
            JOptionPane.showMessageDialog(this,
                "Drive link saved for \"" + book.getTitle() + "\".\n" +
                "Family members can now open this PDF directly from Drive.",
                "Done", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearDriveLink() {
        Book book = selectedBook();
        if (book == null) { JOptionPane.showMessageDialog(this, "Select a book first."); return; }
        if (!book.hasDriveLink()) {
            JOptionPane.showMessageDialog(this, "This book has no Drive link set."); return;
        }
        int ok = JOptionPane.showConfirmDialog(this,
            "Clear Drive link from \"" + book.getTitle() + "\"?",
            "Confirm", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) {
            book.setPdfDriveUrl("");
            try { manager.updateBook(book); autoSave(); refresh(); }
            catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage()); }
        }
    }

    private void openDriveLink() {
        Book book = selectedBook();
        if (book == null) { JOptionPane.showMessageDialog(this, "Select a book first."); return; }
        if (!book.hasDriveLink()) {
            JOptionPane.showMessageDialog(this,
                "No Drive link set for this book.\nUse 'Set Drive Link' to add one.");
            return;
        }
        try {
            Desktop.getDesktop().browse(new URI(book.getPdfDriveUrl()));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Cannot open browser.\nDrive link:\n" + book.getPdfDriveUrl(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Double-click: prefer Drive link, fall back to local PDF. */
    private void openBestAvailable() {
        Book book = selectedBook();
        if (book == null) return;
        if (book.hasDriveLink()) {
            openDriveLink();
        } else if (book.hasPdf()) {
            openLocalPdf();
        } else {
            JOptionPane.showMessageDialog(this,
                "No PDF or Drive link attached to \"" + book.getTitle() + "\".\n" +
                "Use 'Upload Local PDF' or 'Set Drive Link'.");
        }
    }

    // ── Table Population ──────────────────────────────────────────────────────

    public void refresh() {
        if (tableModel == null) return;
        tableModel.setRowCount(0);
        tableModel.setColumnCount(0);
        for (String c : new String[]{"ID", "Title", "Author", "Local PDF", "Drive Link", "Status"})
            tableModel.addColumn(c);

        List<Book> all = manager.getAllBooks();
        int withLocal = 0, withDrive = 0, withBoth = 0;

        for (Book b : all) {
            boolean hasLocal = b.hasPdf();
            boolean hasDrive = b.hasDriveLink();
            if (hasLocal) withLocal++;
            if (hasDrive) withDrive++;
            if (hasLocal && hasDrive) withBoth++;

            String localCell = hasLocal ? "✔  Linked" : "—";
            String driveCell = hasDrive ? "✔  Linked ☁" : "—";
            String statusCell;
            if (hasLocal && hasDrive) statusCell = "Both ✔";
            else if (hasLocal)        statusCell = "Local only";
            else if (hasDrive)        statusCell = "Drive only ☁";
            else                      statusCell = "No PDF";

            tableModel.addRow(new Object[]{
                b.getId(), b.getTitle(), b.getAuthor(),
                localCell, driveCell, statusCell
            });
        }

        // Column widths
        table.getColumnModel().getColumn(0).setPreferredWidth(60);
        table.getColumnModel().getColumn(1).setPreferredWidth(240);
        table.getColumnModel().getColumn(2).setPreferredWidth(160);
        table.getColumnModel().getColumn(3).setPreferredWidth(100);
        table.getColumnModel().getColumn(4).setPreferredWidth(120);
        table.getColumnModel().getColumn(5).setPreferredWidth(100);

        countLabel.setText(String.format(
            "  %d books total  •  %d with local PDF  •  %d with Drive link  •  %d with both",
            all.size(), withLocal, withDrive, withBoth));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Book selectedBook() {
        int view = table.getSelectedRow();
        if (view < 0) return null;
        int model = table.convertRowIndexToModel(view);
        String id = String.valueOf(tableModel.getValueAt(model, COL_ID));
        return manager.findById(id);
    }

    private void autoSave() {
        try { manager.saveToFile(booksFile); }
        catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Auto-save failed:\n" + ex.getMessage(), "Warning", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** Google blue styled button for Drive actions. */
    private JButton buildDriveButton(String text) {
        JButton btn = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = new Color(0x1a73e8);
                g2.setColor(getModel().isPressed()  ? base.darker()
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
}
