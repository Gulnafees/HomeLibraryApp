package library.panels;

import library.models.UserReview;
import library.models.Person;
import library.services.ReviewService;
import library.utils.Theme;
import library.utils.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Reviews & comments panel.
 * All users can submit a review; admin can see every review.
 */
public class ReviewsPanel extends JPanel {

    private final ReviewService reviews;
    private final Person user;
    private final String username;

    private JTable table;
    private DefaultTableModel tableModel;
    private JLabel summaryLabel;
    private JLabel statusLabel;
    private JTextField titleField;
    private JTextArea commentArea;
    private JComboBox<String> ratingBox;
    private JTextArea detailArea;
    private JButton deleteBtn;

    public ReviewsPanel(ReviewService reviews, Person user, String username) {
        this.reviews = reviews;
        this.user = user;
        this.username = username;
        setLayout(new BorderLayout());
        setBackground(Theme.CONTENT_BG);
        buildUI();
    }

    private void buildUI() {
        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(24, 28, 24, 28));

        boolean isAdmin = user.canEditBooks();
        root.add(UIUtils.pageHeader("Reviews & Comments",
            isAdmin
                ? "Read every review, comment, and rating submitted by users"
                : "Share your feedback and see your review history"));
        root.add(Box.createVerticalStrut(16));
        root.add(aligned(buildSubmitCard()));
        root.add(Box.createVerticalStrut(16));
        root.add(aligned(buildTableCard(isAdmin)));

        JScrollPane scroll = new JScrollPane(root);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.CONTENT_BG);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel buildSubmitCard() {
        UIUtils.RoundedCard card = new UIUtils.RoundedCard(12);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(18, 18, 18, 18));

        JLabel heading = new JLabel("Write a Review");
        heading.setFont(Theme.FONT_SUBHEAD);
        heading.setForeground(Theme.TEXT_PRIMARY);
        card.add(heading, BorderLayout.NORTH);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JPanel ratingRow = new JPanel(new BorderLayout(12, 0));
        ratingRow.setOpaque(false);
        ratingRow.add(UIUtils.fieldLabel("Rating"), BorderLayout.WEST);
        ratingBox = UIUtils.comboBox(new String[]{
            "5 — Excellent",
            "4 — Good",
            "3 — Average",
            "2 — Below Average",
            "1 — Poor"
        });
        ratingBox.setSelectedIndex(0);
        ratingBox.setPreferredSize(new Dimension(220, 36));
        ratingRow.add(ratingBox, BorderLayout.EAST);
        form.add(ratingRow);
        form.add(Box.createVerticalStrut(12));

        JPanel titleRow = new JPanel(new BorderLayout(0, 4));
        titleRow.setOpaque(false);
        titleRow.add(UIUtils.fieldLabel("Title (optional)"), BorderLayout.NORTH);
        titleField = UIUtils.textField("Short heading for your feedback");
        titleRow.add(titleField, BorderLayout.CENTER);
        form.add(titleRow);
        form.add(Box.createVerticalStrut(12));

        JLabel commentLabel = UIUtils.fieldLabel("Comment");
        form.add(commentLabel);
        form.add(Box.createVerticalStrut(4));

        commentArea = new JTextArea(5, 20);
        commentArea.setLineWrap(true);
        commentArea.setWrapStyleWord(true);
        commentArea.setFont(Theme.FONT_BODY);
        commentArea.setBackground(Theme.INPUT_BG);
        commentArea.setForeground(Theme.TEXT_PRIMARY);
        commentArea.setCaretColor(Theme.ACCENT);
        commentArea.setBorder(new EmptyBorder(10, 12, 10, 12));

        JScrollPane commentScroll = new JScrollPane(commentArea);
        commentScroll.setBorder(new UIUtils.RoundedBorder(Theme.INPUT_BORDER, 8));
        commentScroll.getViewport().setBackground(Theme.INPUT_BG);
        form.add(commentScroll);

        form.add(Box.createVerticalStrut(12));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);

        JButton submitBtn = UIUtils.primaryButton("Submit Review");
        submitBtn.addActionListener(e -> submitReview());
        actions.add(submitBtn);

        JButton clearBtn = UIUtils.secondaryButton("Clear");
        clearBtn.addActionListener(e -> {
            titleField.setText("");
            commentArea.setText("");
            ratingBox.setSelectedIndex(0);
            statusLabel.setText(" ");
        });
        actions.add(clearBtn);

        form.add(actions);
        card.add(form, BorderLayout.CENTER);

        statusLabel = new JLabel(" ");
        statusLabel.setFont(Theme.FONT_SMALL);
        statusLabel.setForeground(Theme.TEXT_MUTED);
        card.add(statusLabel, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildTableCard(boolean isAdmin) {
        UIUtils.RoundedCard card = new UIUtils.RoundedCard(12);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(18, 18, 18, 18));

        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);

        JLabel heading = new JLabel(isAdmin ? "All Submitted Reviews" : "Your Reviews");
        heading.setFont(Theme.FONT_SUBHEAD);
        heading.setForeground(Theme.TEXT_PRIMARY);
        topRow.add(heading, BorderLayout.WEST);

        summaryLabel = UIUtils.subLabel(" ");
        topRow.add(summaryLabel, BorderLayout.EAST);

        card.add(topRow, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(new Object[]{"Date", "User", "Rating", "Title", "Comment", "ID"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        UIUtils.styleTable(table);
        table.setRowHeight(38);
        table.getColumnModel().getColumn(5).setMinWidth(0);
        table.getColumnModel().getColumn(5).setMaxWidth(0);
        table.getSelectionModel().addListSelectionListener(e -> showSelectedReview());

        JScrollPane tableScroll = UIUtils.scrollTable(table);
        card.add(tableScroll, BorderLayout.CENTER);

        JPanel detailCard = new JPanel(new BorderLayout(0, 8));
        detailCard.setOpaque(false);
        detailCard.setBorder(new EmptyBorder(4, 0, 0, 0));

        detailArea = new JTextArea(4, 20);
        detailArea.setEditable(false);
        detailArea.setLineWrap(true);
        detailArea.setWrapStyleWord(true);
        detailArea.setFont(Theme.FONT_BODY);
        detailArea.setBackground(Theme.CARD_BG);
        detailArea.setForeground(Theme.TEXT_PRIMARY);
        detailArea.setBorder(new EmptyBorder(10, 12, 10, 12));

        JScrollPane detailScroll = new JScrollPane(detailArea);
        detailScroll.setBorder(new UIUtils.RoundedBorder(Theme.CARD_BORDER, 8));
        detailScroll.getViewport().setBackground(Theme.CARD_BG);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);

        JButton refreshBtn = UIUtils.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refresh());
        toolbar.add(refreshBtn);

        deleteBtn = UIUtils.dangerButton("Delete Selected");
        deleteBtn.setVisible(isAdmin);
        deleteBtn.addActionListener(e -> deleteSelected());
        toolbar.add(deleteBtn);

        detailCard.add(toolbar, BorderLayout.NORTH);
        detailCard.add(detailScroll, BorderLayout.CENTER);

        card.add(detailCard, BorderLayout.SOUTH);
        refresh();
        return card;
    }

    private void submitReview() {
        String comment = commentArea.getText().trim();
        if (comment.isBlank()) {
            statusLabel.setForeground(Theme.DANGER);
            statusLabel.setText("Please write a comment before submitting.");
            return;
        }

        int rating = 5 - ratingBox.getSelectedIndex();
        String title = titleField.getText().trim();
        reviews.submit(username, user.getName(), rating, title, comment);

        titleField.setText("");
        commentArea.setText("");
        ratingBox.setSelectedIndex(0);
        statusLabel.setForeground(Theme.SUCCESS);
        statusLabel.setText("✓ Your review was saved.");
        refresh();
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        int modelRow = table.convertRowIndexToModel(row);
        String id = String.valueOf(tableModel.getValueAt(modelRow, 5));
        int ok = JOptionPane.showConfirmDialog(this,
            "Delete this review?",
            "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;
        if (reviews.delete(id)) {
            refresh();
            statusLabel.setForeground(Theme.SUCCESS);
            statusLabel.setText("✓ Review deleted.");
        }
    }

    public void refresh() {
        boolean isAdmin = user.canEditBooks();
        List<UserReview> list = isAdmin ? reviews.getAll() : reviews.getByUser(username);

        tableModel.setRowCount(0);
        for (UserReview r : list) {
            tableModel.addRow(new Object[]{
                r.getSubmittedOn().toString(),
                isAdmin ? r.getDisplayName() : r.getDisplayName(),
                r.getRatingStars(),
                r.getSummary(),
                shorten(r.getComment(), 90),
                r.getId()
            });
        }

        double avg = reviews.getAverageRating(list);
        summaryLabel.setText(list.size() + " review(s)" + (list.isEmpty() ? "" : String.format(" • avg %.1f/5", avg)));
        if (detailArea != null) {
            detailArea.setText(list.isEmpty()
                ? "No reviews yet."
                : "Select a review to read the full comment.");
        }
        if (deleteBtn != null) {
            deleteBtn.setEnabled(isAdmin && table.getSelectedRow() >= 0);
        }
    }

    private void showSelectedReview() {
        if (table == null || detailArea == null) return;
        int row = table.getSelectedRow();
        if (row < 0) {
            detailArea.setText("Select a review to read the full comment.");
            if (deleteBtn != null) deleteBtn.setEnabled(false);
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        String date = String.valueOf(tableModel.getValueAt(modelRow, 0));
        String userName = String.valueOf(tableModel.getValueAt(modelRow, 1));
        String rating = String.valueOf(tableModel.getValueAt(modelRow, 2));
        String title = String.valueOf(tableModel.getValueAt(modelRow, 3));
        String comment = String.valueOf(tableModel.getValueAt(modelRow, 4));
        detailArea.setText(
            "Date: " + date + "\n" +
            "User: " + userName + "\n" +
            "Rating: " + rating + "\n" +
            "Title: " + title + "\n\n" +
            comment
        );
        if (deleteBtn != null) deleteBtn.setEnabled(user.canEditBooks());
    }

    private String shorten(String text, int max) {
        if (text == null) return "";
        String clean = text.replaceAll("\\s+", " ").trim();
        return clean.length() <= max ? clean : clean.substring(0, max - 1) + "…";
    }

    private JPanel aligned(JPanel card) {
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        return card;
    }
}
