package library.dialogs;

import library.models.Book;
import library.utils.FileUtil;
import library.utils.Theme;
import library.utils.UIUtils;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Locale;

/**
 * Read-only detail view for a single book.
 * Shows cover image, all metadata, and action buttons.
 */
public class BookDetailsDialog extends JDialog {

    public enum Action { NONE, EDIT, LEND, RETURN }

    private Action selectedAction = Action.NONE;

    public BookDetailsDialog(Frame owner, Book book, boolean canEdit, boolean canBorrow) {
        super(owner, "Book Details", true);
        setSize(680, 520);
        setLocationRelativeTo(owner);
        setResizable(true);
        buildUI(book, canEdit, canBorrow);
    }

    private void buildUI(Book book, boolean canEdit, boolean canBorrow) {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.CARD_BG);
        setContentPane(root);

        // ─── Header ───
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.SIDEBAR_BG);
        header.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel(book.getTitle());
        title.setFont(Theme.FONT_HEADING);
        title.setForeground(Color.WHITE);

        JLabel author = new JLabel("by " + book.getAuthor());
        author.setFont(Theme.FONT_BODY);
        author.setForeground(Theme.SIDEBAR_TEXT);

        JPanel titleBox = new JPanel(new BorderLayout(0, 4));
        titleBox.setOpaque(false);
        titleBox.add(title, BorderLayout.NORTH);
        titleBox.add(author, BorderLayout.CENTER);

        // Status badge
        String statusText = book.isAvailable() ? "Available" : "Lent Out";
        Color statusBg = book.isAvailable() ? Theme.SUCCESS_LIGHT : Theme.WARNING_LIGHT;
        Color statusFg = book.isAvailable() ? Theme.SUCCESS.darker() : Theme.WARNING.darker();
        JLabel statusBadge = UIUtils.badge(statusText, statusBg, statusFg);

        header.add(titleBox,     BorderLayout.WEST);
        header.add(statusBadge, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // ─── Body ───
        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setBackground(Theme.CARD_BG);
        body.setBorder(new EmptyBorder(20, 24, 16, 24));

        // Left: cover image
        JPanel coverPanel = buildCoverPanel(book);
        body.add(coverPanel, BorderLayout.WEST);

        // Right: metadata grid
        JPanel metaPanel = buildMetaPanel(book);
        JScrollPane metaScroll = new JScrollPane(metaPanel);
        metaScroll.setBorder(null);
        metaScroll.getViewport().setBackground(Theme.CARD_BG);
        body.add(metaScroll, BorderLayout.CENTER);

        root.add(body, BorderLayout.CENTER);

        // ─── Footer ───
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        footer.setBackground(Theme.HEADER_BG);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.SEPARATOR));

        JButton closeBtn = UIUtils.secondaryButton("Close");
        closeBtn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.INPUT_BORDER), new EmptyBorder(7, 16, 7, 16)));
        closeBtn.addActionListener(e -> dispose());

        footer.add(closeBtn);

        if (book.hasPdf()) {
            JButton pdfBtn = UIUtils.primaryButton("Open Local PDF");
            pdfBtn.addActionListener(e -> {
                try { FileUtil.openFile(book.getPdfPath()); }
                catch (IOException ex) {
                    JOptionPane.showMessageDialog(this, "Cannot open PDF:\n" + ex.getMessage());
                }
            });
            footer.add(pdfBtn);
        }

        if (book.hasDriveLink()) {
            JButton driveBtn = new JButton("  ☁  Open from Drive") {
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
            driveBtn.setFont(Theme.FONT_BODY);
            driveBtn.setForeground(Color.WHITE);
            driveBtn.setFocusPainted(false);
            driveBtn.setContentAreaFilled(false);
            driveBtn.setBorderPainted(false);
            driveBtn.setBorder(new EmptyBorder(9, 18, 9, 18));
            driveBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            driveBtn.addActionListener(e -> {
                try {
                    java.awt.Desktop.getDesktop()
                        .browse(new java.net.URI(book.getPdfDriveUrl()));
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this,
                        "Cannot open browser.\nDrive link:\n" + book.getPdfDriveUrl());
                }
            });
            footer.add(driveBtn);
        }

        if (canBorrow) {
            if (book.isAvailable()) {
                JButton lendBtn = UIUtils.successButton("Lend Book");
                lendBtn.addActionListener(e -> { selectedAction = Action.LEND; dispose(); });
                footer.add(lendBtn);
            } else {
                JButton returnBtn = UIUtils.warningButton("Return Book");
                returnBtn.addActionListener(e -> { selectedAction = Action.RETURN; dispose(); });
                footer.add(returnBtn);
            }
        }

        if (canEdit) {
            JButton editBtn = UIUtils.primaryButton("Edit Book");
            editBtn.addActionListener(e -> { selectedAction = Action.EDIT; dispose(); });
            footer.add(editBtn);
        }

        root.add(footer, BorderLayout.SOUTH);
    }

    private JPanel buildCoverPanel(Book book) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.CARD_BG);
        panel.setPreferredSize(new Dimension(140, 0));

        JLabel coverLabel = new JLabel();
        coverLabel.setPreferredSize(new Dimension(130, 175));
        coverLabel.setHorizontalAlignment(SwingConstants.CENTER);
        coverLabel.setVerticalAlignment(SwingConstants.CENTER);
        coverLabel.setBorder(BorderFactory.createLineBorder(Theme.CARD_BORDER));
        coverLabel.setBackground(Theme.CONTENT_BG);
        coverLabel.setOpaque(true);

        if (book.hasCover() && FileUtil.exists(book.getCoverImagePath())) {
            try {
                BufferedImage img = ImageIO.read(new File(book.getCoverImagePath()));
                if (img != null) {
                    Image scaled = img.getScaledInstance(130, 175, Image.SCALE_SMOOTH);
                    coverLabel.setIcon(new ImageIcon(scaled));
                }
            } catch (IOException ignored) {}
        }

        if (coverLabel.getIcon() == null) {
            coverLabel.setText("<html><center style='color:#94a3b8;font-size:11px;'>"
                    + "No Cover<br>Image</center></html>");
            coverLabel.setForeground(Theme.TEXT_MUTED);
        }

        JLabel idLabel = new JLabel(book.getId(), SwingConstants.CENTER);
        idLabel.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        idLabel.setForeground(Theme.TEXT_MUTED);
        idLabel.setBorder(new EmptyBorder(6, 0, 0, 0));

        panel.add(coverLabel, BorderLayout.NORTH);
        panel.add(idLabel,    BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildMetaPanel(Book book) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Theme.CARD_BG);

        addSection(p, "Basic Information");
        addMeta(p, "Language",    book.getLanguage());
        addMeta(p, "Genre",       book.getGenre());
        addMeta(p, "Volumes",     String.valueOf(book.getVolumes()));
        addMeta(p, "Copies",      String.valueOf(book.getNoOfBooks()));
        addMeta(p, "Rating",      book.getRating().isBlank() ? "—" : book.getRating());
        addMeta(p, "Ownership",   book.getOwnershipType().toString());
        addMeta(p, "Owner",       book.getOwner().isBlank() ? "—" : book.getOwner());

        addSection(p, "Library Location");
        addMeta(p, "Location",    book.locationText());
        addMeta(p, "Cupboard",    book.getCupboard().isBlank() ? "—" : book.getCupboard());
        addMeta(p, "Shelf",       book.getShelfName().isBlank() ? "—" : book.getShelfName());

        addSection(p, "Reading & Finance");
        addMeta(p, "Reading Status", book.getReadingStatus());
        addMeta(p, "Progress",     book.progressText());
        addMeta(p, "Price",       String.format(Locale.US, "Rs %.2f", book.getPrice()));

        addSection(p, "Lending Info");
        addMeta(p, "Status",      book.availabilityText());
        if (!book.isAvailable()) {
            addMeta(p, "Borrowed By",  book.getBorrowedBy());
            addMeta(p, "Borrow Date",  book.getBorrowDate());
        }

        addSection(p, "Digital Files");
        addMeta(p, "Local PDF",    book.hasPdf()       ? "Linked" : "Not linked");
        addMeta(p, "Drive PDF",    book.hasDriveLink() ? "Linked ☁" : "Not linked");
        addMeta(p, "Cover",        book.hasCover()     ? "Linked" : "Not linked");

        return p;
    }

    private void addSection(JPanel p, String title) {
        p.add(Box.createVerticalStrut(10));
        JLabel l = new JLabel(title.toUpperCase());
        l.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        l.setForeground(Theme.TEXT_MUTED);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(l);
        JSeparator sep = new JSeparator();
        sep.setForeground(Theme.SEPARATOR);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        p.add(sep);
        p.add(Box.createVerticalStrut(6));
    }

    private void addMeta(JPanel p, String key, String value) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(Theme.CARD_BG);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel keyLabel = new JLabel(key);
        keyLabel.setFont(Theme.FONT_SMALL);
        keyLabel.setForeground(Theme.TEXT_SECONDARY);
        keyLabel.setPreferredSize(new Dimension(110, 22));

        JLabel valLabel = new JLabel(value == null || value.isBlank() ? "—" : value);
        valLabel.setFont(Theme.FONT_BODY);
        valLabel.setForeground(Theme.TEXT_PRIMARY);

        row.add(keyLabel, BorderLayout.WEST);
        row.add(valLabel, BorderLayout.CENTER);
        p.add(row);
    }

    public Action getSelectedAction() { return selectedAction; }
}
