package library.dialogs;

import library.models.*;
import library.utils.FileUtil;
import library.utils.Theme;
import library.utils.UIUtils;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Locale;

/**
 * Dialog for adding a new book or editing an existing one.
 * Fields are organized into logical card sections.
 */
public class AddBookDialog extends JDialog {

    private Book result;
    private final Book existing;   // null if adding, non-null if editing
    private final String nextId;

    // Form fields
    private JTextField idField, titleField, authorField, languageField, genreField;
    private JTextField volumesField, copiesField, priceField;
    private JTextField cupboardField, shelfField, ownerField, ratingField, progressField;
    private JComboBox<String> statusBox;
    private JComboBox<OwnershipType> ownershipBox;
    private JTextField coverPathField, pdfPathField, driveUrlField;
    private JLabel coverPreview;

    public AddBookDialog(Frame owner, Book existing, String nextId) {
        super(owner, existing == null ? "Add New Book" : "Edit Book", true);
        this.existing = existing;
        this.nextId   = nextId;
        setSize(760, 640);
        setLocationRelativeTo(owner);
        setResizable(true);
        buildUI();
        if (existing != null) fillFrom(existing);
    }

    // ── Build ─────────────────────────────────────────────────────────────────

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(Theme.CONTENT_BG);
        setContentPane(root);

        // ─── Header ───
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.SIDEBAR_BG);
        header.setBorder(new EmptyBorder(18, 24, 18, 24));

        String titleText = existing == null ? "Add New Book" : "Edit: " + existing.getTitle();
        JLabel title = new JLabel(titleText);
        title.setFont(Theme.FONT_HEADING);
        title.setForeground(Color.WHITE);

        JLabel sub = new JLabel(existing == null
                ? "Fill in the book details below"
                : "Update the book information");
        sub.setFont(Theme.FONT_SMALL);
        sub.setForeground(Theme.SIDEBAR_TEXT);

        JPanel titleBox = new JPanel(new BorderLayout(0, 4));
        titleBox.setOpaque(false);
        titleBox.add(title, BorderLayout.NORTH);
        titleBox.add(sub,   BorderLayout.CENTER);
        header.add(titleBox, BorderLayout.WEST);

        root.add(header, BorderLayout.NORTH);

        // ─── Scrollable form area ───
        JPanel formWrapper = new JPanel(new BorderLayout());
        formWrapper.setBackground(Theme.CONTENT_BG);
        formWrapper.setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel cols = new JPanel(new GridLayout(1, 2, 16, 0));
        cols.setOpaque(false);
        cols.add(buildLeftColumn());
        cols.add(buildRightColumn());

        JScrollPane scroll = new JScrollPane(cols);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.CONTENT_BG);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        formWrapper.add(scroll, BorderLayout.CENTER);
        root.add(formWrapper, BorderLayout.CENTER);

        // ─── Footer buttons ───
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
        footer.setBackground(Theme.HEADER_BG);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.SEPARATOR));

        JButton cancel = UIUtils.secondaryButton("Cancel");
        cancel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.INPUT_BORDER, 1),
            new EmptyBorder(8, 18, 8, 18)));
        cancel.addActionListener(e -> { result = null; dispose(); });

        JButton save = UIUtils.primaryButton(existing == null ? "  Add Book  " : "  Save Changes  ");
        save.addActionListener(e -> saveBook());

        footer.add(cancel);
        footer.add(save);
        root.add(footer, BorderLayout.SOUTH);
    }

    private JPanel buildLeftColumn() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);

        // ─── Identity card ───
        JPanel idCard = sectionCard("Book Identity");
        idField     = field(idCard, "Book ID",   "Auto-generated if empty");
        titleField  = field(idCard, "Title *",   "Book title (required)");
        authorField = field(idCard, "Author *",  "Author name (required)");
        addCard(p, idCard);

        // ─── Classification card ───
        JPanel classCard = sectionCard("Classification");
        languageField = field(classCard, "Language", "e.g. English, Urdu, Pashto");
        genreField    = field(classCard, "Genre",    "e.g. Fiction, Islamic, History");
        addRow(classCard, "Reading Status", statusBox = new JComboBox<>(
            new String[]{"Pending", "Reading", "Completed", "Abandoned"}));
        progressField = field(classCard, "Progress %", "0 - 100 (personal reading progress)");
        addRow(classCard, "Ownership Type", ownershipBox = new JComboBox<>(OwnershipType.values()));
        addCard(p, classCard);

        // ─── Cover Image card ───
        JPanel coverCard = sectionCard("Cover Image");
        coverPathField = UIUtils.textField("Path to image (JPG/PNG)");
        coverPathField.setEditable(false);
        coverPathField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        coverPathField.setAlignmentX(Component.LEFT_ALIGNMENT);

        coverPreview = new JLabel();
        coverPreview.setPreferredSize(new Dimension(100, 130));
        coverPreview.setHorizontalAlignment(SwingConstants.CENTER);
        coverPreview.setVerticalAlignment(SwingConstants.CENTER);
        coverPreview.setFont(Theme.FONT_SMALL);
        coverPreview.setForeground(Theme.TEXT_MUTED);
        coverPreview.setText("No image");
        coverPreview.setBorder(BorderFactory.createLineBorder(Theme.CARD_BORDER));

        JButton chooseCover = UIUtils.secondaryButton("Browse Image");
        chooseCover.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.INPUT_BORDER, 1),
            new EmptyBorder(6, 12, 6, 12)));
        chooseCover.addActionListener(e -> chooseCoverImage());

        JButton clearCover = UIUtils.iconButton("✕ Clear", "Remove cover image");
        clearCover.addActionListener(e -> {
            coverPathField.setText("");
            coverPreview.setIcon(null);
            coverPreview.setText("No image");
        });

        JPanel coverBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        coverBtns.setOpaque(false);
        coverBtns.add(chooseCover);
        coverBtns.add(clearCover);

        JPanel coverRow = new JPanel(new BorderLayout(12, 0));
        coverRow.setOpaque(false);
        coverRow.add(coverPreview, BorderLayout.WEST);
        JPanel coverRight = new JPanel();
        coverRight.setLayout(new BoxLayout(coverRight, BoxLayout.Y_AXIS));
        coverRight.setOpaque(false);
        coverRight.add(coverPathField);
        coverRight.add(Box.createVerticalStrut(6));
        coverRight.add(coverBtns);
        coverRow.add(coverRight, BorderLayout.CENTER);

        coverCard.add(coverRow);
        addCard(p, coverCard);

        return p;
    }

    private JPanel buildRightColumn() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);

        // ─── Physical Details card ───
        JPanel physCard = sectionCard("Physical Details");
        volumesField  = field(physCard, "Volumes",      "Number of volumes");
        copiesField   = field(physCard, "Copies",       "Total copies owned");
        priceField    = field(physCard, "Price (Rs)",   "Purchase price");
        ratingField   = field(physCard, "Rating",       "e.g. 4.5 or Excellent");
        ownerField    = field(physCard, "Buyer / Owner","Who purchased this book");
        addCard(p, physCard);

        // ─── Location card ───
        JPanel locCard = sectionCard("Library Location");
        cupboardField = field(locCard, "Cupboard #", "e.g. 1, A, Main");
        shelfField    = field(locCard, "Shelf Name", "e.g. Islamic, Reference");
        addCard(p, locCard);

        // ─── Digital PDF card ───
        JPanel pdfCard = sectionCard("Digital Book (PDF)");
        pdfPathField = UIUtils.textField("Path to PDF file");
        pdfPathField.setEditable(false);
        pdfPathField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        pdfPathField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton choosePdf = UIUtils.secondaryButton("Browse PDF");
        choosePdf.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.INPUT_BORDER, 1),
            new EmptyBorder(6, 12, 6, 12)));
        choosePdf.addActionListener(e -> choosePdfFile());

        JButton clearPdf = UIUtils.iconButton("✕ Clear", "Remove PDF link");
        clearPdf.addActionListener(e -> pdfPathField.setText(""));

        JPanel pdfBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pdfBtns.setOpaque(false);
        pdfBtns.add(choosePdf);
        pdfBtns.add(clearPdf);

        // Google Drive URL field
        JLabel driveLabel = UIUtils.fieldLabel("Google Drive Link  ☁");
        driveLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        driveUrlField = UIUtils.textField("Paste shareable Google Drive link here");
        driveUrlField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        driveUrlField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel driveHint = UIUtils.subLabel(
            "In Google Drive: right-click PDF → Share → Copy link → paste above");
        driveHint.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel pdfNote = UIUtils.subLabel("Local PDF is copied to assets/pdfs/ for offline use.");
        pdfNote.setAlignmentX(Component.LEFT_ALIGNMENT);

        pdfCard.add(pdfPathField);
        pdfCard.add(Box.createVerticalStrut(6));
        pdfCard.add(pdfBtns);
        pdfCard.add(Box.createVerticalStrut(10));
        pdfCard.add(driveLabel);
        pdfCard.add(Box.createVerticalStrut(4));
        pdfCard.add(driveUrlField);
        pdfCard.add(Box.createVerticalStrut(4));
        pdfCard.add(driveHint);
        pdfCard.add(Box.createVerticalStrut(6));
        pdfCard.add(pdfNote);
        addCard(p, pdfCard);

        return p;
    }

    // ── Section card helpers ──────────────────────────────────────────────────

    private JPanel sectionCard(String sectionTitle) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.CARD_BORDER, 1),
            new EmptyBorder(14, 14, 14, 14)));

        JLabel label = new JLabel(sectionTitle.toUpperCase());
        label.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        label.setForeground(Theme.TEXT_MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        JSeparator sep = new JSeparator();
        sep.setForeground(Theme.SEPARATOR);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));

        card.add(label);
        card.add(Box.createVerticalStrut(6));
        card.add(sep);
        card.add(Box.createVerticalStrut(10));
        return card;
    }

    private JTextField field(JPanel card, String label, String hint) {
        JLabel l = UIUtils.fieldLabel(label);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(l);
        card.add(Box.createVerticalStrut(4));
        JTextField tf = UIUtils.textField(hint);
        tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        tf.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(tf);
        card.add(Box.createVerticalStrut(10));
        return tf;
    }

    private void addRow(JPanel card, String label, JComponent comp) {
        JLabel l = UIUtils.fieldLabel(label);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(l);
        card.add(Box.createVerticalStrut(4));
        comp.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        comp.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(comp);
        card.add(Box.createVerticalStrut(10));
    }

    private void addCard(JPanel parent, JPanel card) {
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(card);
        parent.add(Box.createVerticalStrut(12));
    }

    // ── File choosers ─────────────────────────────────────────────────────────

    private void chooseCoverImage() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Choose Cover Image");
        fc.setFileFilter(new FileNameExtensionFilter("Image files (JPG, PNG, JPEG)", "jpg", "jpeg", "png"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = fc.getSelectedFile();
            try {
                String saved = FileUtil.saveCoverImage(f);
                coverPathField.setText(saved);
                loadCoverPreview(saved);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Could not copy image: " + ex.getMessage());
            }
        }
    }

    private void choosePdfFile() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Choose PDF File");
        fc.setFileFilter(new FileNameExtensionFilter("PDF files", "pdf"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = fc.getSelectedFile();
            try {
                String saved = FileUtil.savePdf(f);
                pdfPathField.setText(saved);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Could not copy PDF: " + ex.getMessage());
            }
        }
    }

    private void loadCoverPreview(String path) {
        try {
            BufferedImage img = ImageIO.read(new File(path));
            if (img != null) {
                Image scaled = img.getScaledInstance(100, 130, Image.SCALE_SMOOTH);
                coverPreview.setIcon(new ImageIcon(scaled));
                coverPreview.setText(null);
            }
        } catch (Exception ignored) {
            coverPreview.setText("Preview N/A");
        }
    }

    // ── Fill / Save ───────────────────────────────────────────────────────────

    private void fillFrom(Book b) {
        idField.setText(b.getId());
        titleField.setText(b.getTitle());
        authorField.setText(b.getAuthor());
        languageField.setText(b.getLanguage());
        genreField.setText(b.getGenre());
        volumesField.setText(String.valueOf(b.getVolumes()));
        copiesField.setText(String.valueOf(b.getNoOfBooks()));
        priceField.setText(String.format(Locale.US, "%.2f", b.getPrice()));
        ratingField.setText(b.getRating());
        ownerField.setText(b.getOwner());
        cupboardField.setText(b.getCupboard());
        shelfField.setText(b.getShelfName());
        statusBox.setSelectedItem(b.getReadingStatus());
        progressField.setText(String.valueOf(b.getProgressPercent()));
        ownershipBox.setSelectedItem(b.getOwnershipType());
        coverPathField.setText(b.getCoverImagePath());
        pdfPathField.setText(b.getPdfPath());
        driveUrlField.setText(b.getPdfDriveUrl());
        if (b.hasCover()) loadCoverPreview(b.getCoverImagePath());
    }

    private void saveBook() {
        String title = titleField.getText().trim();
        if (title.isBlank()) {
            JOptionPane.showMessageDialog(this, "Title is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            titleField.requestFocus();
            return;
        }

        String id = idField.getText().trim();
        if (id.isBlank()) id = nextId;

        OwnershipType otype = (OwnershipType) ownershipBox.getSelectedItem();
        Book book = BookFactory.create(otype, id, title, authorField.getText().trim());

        book.setLanguage(languageField.getText().trim());
        book.setGenre(genreField.getText().trim());
        book.setVolumes(safeInt(volumesField, 1));
        book.setNoOfBooks(safeInt(copiesField, 1));
        book.setPrice(safeDouble(priceField, 0));
        book.setRating(ratingField.getText().trim());
        book.setOwner(ownerField.getText().trim());
        book.setCupboard(cupboardField.getText().trim());
        book.setShelfName(shelfField.getText().trim());
        book.setReadingStatus((String) statusBox.getSelectedItem());
        book.setProgressPercent(safeInt(progressField, 0));
        book.setOwnershipType(otype);
        book.setCoverImagePath(coverPathField.getText().trim());
        book.setPdfPath(pdfPathField.getText().trim());
        book.setPdfDriveUrl(driveUrlField.getText().trim());

        // Preserve lending info when editing
        if (existing != null) {
            book.setBorrowedBy(existing.getBorrowedBy());
            book.setBorrowDate(existing.getBorrowDate());
        }

        result = book;
        dispose();
    }

    private int safeInt(JTextField f, int def) {
        try { return Math.max(0, Integer.parseInt(f.getText().trim())); }
        catch (NumberFormatException e) { return def; }
    }

    private double safeDouble(JTextField f, double def) {
        try { return Math.max(0, Double.parseDouble(f.getText().trim())); }
        catch (NumberFormatException e) { return def; }
    }

    // ── Result ────────────────────────────────────────────────────────────────

    /** Returns the completed Book, or null if the user cancelled. */
    public Book getResult() { return result; }
}
