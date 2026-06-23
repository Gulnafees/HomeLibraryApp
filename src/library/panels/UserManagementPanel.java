package library.panels;

import library.dialogs.AddUserDialog;
import library.models.UserAccount;
import library.services.AuthService;
import library.utils.Theme;
import library.utils.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Admin-only panel for managing user accounts.
 * Add, view, and remove Family Members and Guests.
 */
public class UserManagementPanel extends JPanel {

    private final AuthService auth;
    private final String      currentUsername;
    private final Frame       ownerFrame;

    private JTable            table;
    private DefaultTableModel tableModel;
    private JLabel            countLabel;

    public UserManagementPanel(AuthService auth, String currentUsername, Frame ownerFrame) {
        this.auth            = auth;
        this.currentUsername = currentUsername;
        this.ownerFrame      = ownerFrame;
        setLayout(new BorderLayout());
        setBackground(Theme.CONTENT_BG);
        buildUI();
    }

    // ── Build ─────────────────────────────────────────────────────────────────

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(24, 28, 24, 28));

        root.add(UIUtils.pageHeader("User Management",
                "Add or remove Family Members and Guest accounts"), BorderLayout.NORTH);
        root.add(buildContent(), BorderLayout.CENTER);

        JScrollPane scroll = new JScrollPane(root);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.CONTENT_BG);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel buildContent() {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);

        // ── Role legend card ──
        p.add(buildRoleCard(), BorderLayout.NORTH);

        // ── Toolbar ──
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(4, 0, 4, 0));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);

        JButton addBtn = UIUtils.primaryButton("+ Add User");
        addBtn.addActionListener(e -> addUser());

        JButton deleteBtn = UIUtils.dangerButton("Remove User");
        deleteBtn.addActionListener(e -> deleteUser());

        JButton resetBtn = UIUtils.warningButton("Reset Password");
        resetBtn.addActionListener(e -> resetPassword());

        left.add(addBtn);
        left.add(deleteBtn);
        left.add(resetBtn);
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

        countLabel = new JLabel("  ");
        countLabel.setFont(Theme.FONT_SMALL);
        countLabel.setForeground(Theme.TEXT_MUTED);
        countLabel.setBorder(new EmptyBorder(6, 14, 6, 14));

        tableCard.add(UIUtils.scrollTable(table), BorderLayout.CENTER);
        tableCard.add(countLabel, BorderLayout.SOUTH);
        p.add(tableCard, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildRoleCard() {
        UIUtils.RoundedCard card = new UIUtils.RoundedCard(10);
        card.setLayout(new GridLayout(1, 3, 14, 0));
        card.setBorder(new EmptyBorder(14, 18, 14, 18));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

        addRoleInfo(card,
            "Admin",
            "Full access — add/edit/remove books, approve requests, manage users.",
            Theme.ACCENT);
        addRoleInfo(card,
            "Family Member",
            "Can browse library and borrow books directly. Cannot edit catalogue.",
            Theme.SUCCESS);
        addRoleInfo(card,
            "Guest",
            "Read-only catalogue access. Can submit borrow requests and access Drive PDFs.",
            Theme.PURPLE);

        return card;
    }

    private void addRoleInfo(JPanel parent, String role, String desc, Color color) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(Theme.CARD_BG);

        JLabel roleLbl = UIUtils.badge(role, Theme.withAlpha(color, 30),
                color.darker());
        roleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel descLbl = UIUtils.subLabel("<html>" + desc + "</html>");
        descLbl.setFont(Theme.FONT_SMALL);

        p.add(roleLbl, BorderLayout.NORTH);
        p.add(descLbl, BorderLayout.CENTER);
        parent.add(p);
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    private void addUser() {
        AddUserDialog dlg = new AddUserDialog(ownerFrame, auth);
        dlg.setVisible(true);
        if (dlg.isCreated()) refresh();
    }

    private void deleteUser() {
        UserAccount acc = selectedAccount();
        if (acc == null) { JOptionPane.showMessageDialog(this, "Select a user first."); return; }

        if (acc.getUsername().equalsIgnoreCase(currentUsername)) {
            JOptionPane.showMessageDialog(this,
                "You cannot delete your own account.", "Not Allowed", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (acc.isAdmin()) {
            JOptionPane.showMessageDialog(this,
                "Admin accounts cannot be removed here.\nEdit users.dat manually if needed.",
                "Not Allowed", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int ok = JOptionPane.showConfirmDialog(this,
            "Remove user '" + acc.getDisplayName() + "' (" + acc.getUsername() + ")?\n" +
            "They will no longer be able to log in.",
            "Confirm Remove", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (ok == JOptionPane.YES_OPTION) {
            auth.deleteUser(acc.getUsername(), currentUsername);
            refresh();
            JOptionPane.showMessageDialog(this,
                "User removed successfully.", "Done", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void resetPassword() {
        UserAccount acc = selectedAccount();
        if (acc == null) { JOptionPane.showMessageDialog(this, "Select a user first."); return; }

        JPasswordField newPass    = UIUtils.passwordField("New password");
        JPasswordField confirmPass= UIUtils.passwordField("Confirm password");
        newPass.setPreferredSize(new Dimension(260, 36));
        confirmPass.setPreferredSize(new Dimension(260, 36));

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Theme.CARD_BG);
        form.add(new JLabel("Resetting password for: " + acc.getDisplayName()
                + " (" + acc.getUsername() + ")"));
        form.add(Box.createVerticalStrut(10));
        form.add(new JLabel("New Password:"));    form.add(newPass);
        form.add(Box.createVerticalStrut(8));
        form.add(new JLabel("Confirm Password:")); form.add(confirmPass);

        int result = JOptionPane.showConfirmDialog(this, form,
            "Reset Password", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        String np = new String(newPass.getPassword());
        String cf = new String(confirmPass.getPassword());

        if (np.length() < 4) {
            JOptionPane.showMessageDialog(this, "Password must be at least 4 characters."); return;
        }
        if (!np.equals(cf)) {
            JOptionPane.showMessageDialog(this, "Passwords do not match."); return;
        }

        auth.adminForceReset(acc.getUsername(), np);
        JOptionPane.showMessageDialog(this,
            "Password reset for " + acc.getDisplayName() + ".\n" +
            "New password: " + np + "\n\nShare this with them securely.",
            "Password Reset", JOptionPane.INFORMATION_MESSAGE);
    }

    // ── Table ─────────────────────────────────────────────────────────────────

    public void refresh() {
        tableModel.setRowCount(0);
        tableModel.setColumnCount(0);
        for (String c : new String[]{"Username", "Full Name", "Role", "Security Q", "Status"})
            tableModel.addColumn(c);

        List<UserAccount> accounts = auth.getAllAccounts();
        for (UserAccount acc : accounts) {
            String secQ    = (acc.getSecurityQuestion() != null && !acc.getSecurityQuestion().isBlank())
                           ? "✔ Set" : "Not set";
            String status  = acc.getUsername().equalsIgnoreCase(currentUsername)
                           ? "● You" : "";
            tableModel.addRow(new Object[]{
                acc.getUsername(), acc.getDisplayName(),
                acc.getRole(), secQ, status
            });
        }

        table.getColumnModel().getColumn(0).setPreferredWidth(120);
        table.getColumnModel().getColumn(1).setPreferredWidth(180);
        table.getColumnModel().getColumn(2).setPreferredWidth(130);
        table.getColumnModel().getColumn(3).setPreferredWidth(90);
        table.getColumnModel().getColumn(4).setPreferredWidth(70);

        countLabel.setText("  " + accounts.size() + " user" + (accounts.size() == 1 ? "" : "s")
                + "  —  "
                + accounts.stream().filter(a -> "Admin".equals(a.getRole())).count() + " admin, "
                + accounts.stream().filter(a -> "FamilyMember".equals(a.getRole())).count() + " family, "
                + accounts.stream().filter(a -> "Guest".equals(a.getRole())).count() + " guests");
    }

    private UserAccount selectedAccount() {
        int row = table.getSelectedRow();
        if (row < 0) return null;
        int model = table.convertRowIndexToModel(row);
        String username = String.valueOf(tableModel.getValueAt(model, 0));
        return auth.findAccount(username);
    }
}
