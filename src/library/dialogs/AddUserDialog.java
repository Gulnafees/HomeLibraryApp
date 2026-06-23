package library.dialogs;

import library.services.AuthService;
import library.utils.Theme;
import library.utils.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Dialog for Admin to create a new Family Member or Guest user.
 */
public class AddUserDialog extends JDialog {

    private final AuthService auth;
    private boolean created = false;

    private JTextField   usernameField;
    private JTextField   displayNameField;
    private JPasswordField passwordField;
    private JPasswordField confirmField;
    private JComboBox<String> roleBox;
    private JLabel statusLabel;

    public AddUserDialog(Frame owner, AuthService auth) {
        super(owner, "Add New User", true);
        this.auth = auth;
        setSize(460, 520);
        setLocationRelativeTo(owner);
        setResizable(false);
        buildUI();
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.CARD_BG);
        setContentPane(root);

        // ── Header ──
        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setBackground(Theme.SIDEBAR_BG);
        header.setBorder(new EmptyBorder(20, 24, 20, 24));
        JLabel title = new JLabel("Add New User");
        title.setFont(Theme.FONT_HEADING);
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Create a Family Member or Guest account");
        sub.setFont(Theme.FONT_SMALL);
        sub.setForeground(Theme.SIDEBAR_TEXT);
        header.add(title, BorderLayout.NORTH);
        header.add(sub,   BorderLayout.CENTER);
        root.add(header, BorderLayout.NORTH);

        // ── Form ──
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Theme.CARD_BG);
        form.setBorder(new EmptyBorder(20, 24, 16, 24));

        // Role selector (first — affects hints below)
        addLabel(form, "Role");
        roleBox = UIUtils.comboBox(new String[]{"Family Member", "Guest"});
        roleBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        roleBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(roleBox);
        form.add(Box.createVerticalStrut(4));

        // Role description
        JLabel roleDesc = UIUtils.subLabel(
            "Family Member: can browse & borrow books.  Guest: can browse & request books.");
        roleDesc.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(roleDesc);
        form.add(Box.createVerticalStrut(14));

        // Username
        addLabel(form, "Username");
        usernameField = UIUtils.textField("e.g. ahmed, sara, uncle_ali");
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        usernameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(usernameField);
        form.add(Box.createVerticalStrut(4));
        JLabel usernameNote = UIUtils.subLabel("Lowercase, no spaces. Used to log in.");
        usernameNote.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(usernameNote);
        form.add(Box.createVerticalStrut(14));

        // Display name
        addLabel(form, "Full Name");
        displayNameField = UIUtils.textField("e.g. Ahmed Khan, Sara Nafees");
        displayNameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        displayNameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(displayNameField);
        form.add(Box.createVerticalStrut(14));

        // Password
        addLabel(form, "Initial Password");
        passwordField = UIUtils.passwordField("Set a password for this user");
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(passwordField);
        form.add(Box.createVerticalStrut(14));

        // Confirm
        addLabel(form, "Confirm Password");
        confirmField = UIUtils.passwordField("Repeat the password");
        confirmField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        confirmField.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(confirmField);
        form.add(Box.createVerticalStrut(12));

        // Status
        statusLabel = new JLabel(" ");
        statusLabel.setFont(Theme.FONT_SMALL);
        statusLabel.setForeground(Theme.DANGER);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(statusLabel);

        root.add(form, BorderLayout.CENTER);

        // ── Footer ──
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        footer.setBackground(Theme.HEADER_BG);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.SEPARATOR));

        JButton cancel = UIUtils.secondaryButton("Cancel");
        cancel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.INPUT_BORDER), new EmptyBorder(7, 16, 7, 16)));
        cancel.addActionListener(e -> dispose());

        JButton create = UIUtils.primaryButton("  Create User  ");
        create.addActionListener(e -> createUser());

        footer.add(cancel);
        footer.add(create);
        root.add(footer, BorderLayout.SOUTH);
    }

    private void addLabel(JPanel p, String text) {
        JLabel l = UIUtils.fieldLabel(text);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(l);
        p.add(Box.createVerticalStrut(4));
    }

    private void createUser() {
        statusLabel.setForeground(Theme.DANGER);

        String username    = usernameField.getText().trim().toLowerCase();
        String displayName = displayNameField.getText().trim();
        String pass        = new String(passwordField.getPassword());
        String confirm     = new String(confirmField.getPassword());
        String roleLabel   = (String) roleBox.getSelectedItem();
        String role        = "Family Member".equals(roleLabel) ? "FamilyMember" : "Guest";

        // Validation
        if (username.isBlank()) {
            statusLabel.setText("Username is required."); return;
        }
        if (!username.matches("[a-z0-9_]+")) {
            statusLabel.setText("Username: only lowercase letters, numbers, underscore."); return;
        }
        if (displayName.isBlank()) {
            statusLabel.setText("Full name is required."); return;
        }
        if (pass.length() < 4) {
            statusLabel.setText("Password must be at least 4 characters."); return;
        }
        if (!pass.equals(confirm)) {
            statusLabel.setText("Passwords do not match."); return;
        }

        boolean ok = auth.createUser(username, pass, role, displayName);
        if (!ok) {
            statusLabel.setText("Username '" + username + "' is already taken."); return;
        }

        created = true;
        JOptionPane.showMessageDialog(this,
            "User created successfully!\n\n" +
            "Name:     " + displayName + "\n" +
            "Username: " + username + "\n" +
            "Role:     " + roleLabel + "\n\n" +
            "They can now log in with these credentials.\n" +
            "Advise them to change their password in Settings.",
            "User Created", JOptionPane.INFORMATION_MESSAGE);
        dispose();
    }

    public boolean isCreated() { return created; }
}
