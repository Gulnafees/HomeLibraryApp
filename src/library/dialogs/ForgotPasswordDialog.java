package library.dialogs;

import library.services.AuthService;
import library.utils.Theme;
import library.utils.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Offline password recovery.
 * Option 1: Answer a pre‑set security question.
 * Option 2: Admin resets another user's password.
 */
public class ForgotPasswordDialog extends JDialog {

    private final AuthService auth;

    public ForgotPasswordDialog(Dialog owner, AuthService auth) {
        super(owner, "Password Recovery", true);
        this.auth = auth;
        setSize(500, 520);
        setLocationRelativeTo(owner);
        setResizable(false);
        buildUI();
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.CARD_BG);
        root.setBorder(new EmptyBorder(24, 32, 24, 32));
        setContentPane(root);

        JLabel title = UIUtils.sectionTitle("Password Recovery");
        title.setBorder(new EmptyBorder(0, 0, 6, 0));

        JLabel sub = UIUtils.subLabel("Choose a recovery method below. No internet required.");
        sub.setBorder(new EmptyBorder(0, 0, 20, 0));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.FONT_BODY);
        tabs.addTab("Security Question", buildSecurityQuestionPanel());
        tabs.addTab("Admin Reset",       buildAdminResetPanel());

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Theme.CARD_BG);
        top.add(title, BorderLayout.NORTH);
        top.add(sub,   BorderLayout.CENTER);

        root.add(top,  BorderLayout.NORTH);
        root.add(tabs, BorderLayout.CENTER);
    }

    // ── Tab 1: Security Question ──────────────────────────────────────────────

    private JPanel buildSecurityQuestionPanel() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Theme.CARD_BG);
        p.setBorder(new EmptyBorder(20, 8, 8, 8));

        JTextField userField = UIUtils.textField("Enter your username");
        userField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        userField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel questionLabel = new JLabel(" ");
        questionLabel.setFont(Theme.FONT_BODY);
        questionLabel.setForeground(Theme.TEXT_PRIMARY);
        questionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField answerField = UIUtils.textField("Your answer");
        answerField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        answerField.setAlignmentX(Component.LEFT_ALIGNMENT);
        answerField.setEnabled(false);

        JPasswordField newPassField = UIUtils.passwordField("New password");
        newPassField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        newPassField.setAlignmentX(Component.LEFT_ALIGNMENT);
        newPassField.setEnabled(false);

        JPasswordField confirmField = UIUtils.passwordField("Confirm new password");
        confirmField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        confirmField.setAlignmentX(Component.LEFT_ALIGNMENT);
        confirmField.setEnabled(false);

        JLabel statusLabel = new JLabel(" ");
        statusLabel.setFont(Theme.FONT_SMALL);
        statusLabel.setForeground(Theme.DANGER);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Look up button
        JButton lookupBtn = UIUtils.secondaryButton("Look Up Question");
        lookupBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        lookupBtn.addActionListener(e -> {
            String user = userField.getText().trim();
            if (user.isBlank()) { statusLabel.setText("Enter a username first."); return; }
            String q = auth.getSecurityQuestion(user);
            if (q == null || q.isBlank()) {
                statusLabel.setText("No security question set for this user.");
                questionLabel.setText(" ");
                answerField.setEnabled(false);
                newPassField.setEnabled(false);
                confirmField.setEnabled(false);
            } else {
                questionLabel.setText("Q: " + q);
                statusLabel.setText(" ");
                answerField.setEnabled(true);
                newPassField.setEnabled(true);
                confirmField.setEnabled(true);
            }
        });

        // Reset button
        JButton resetBtn = UIUtils.primaryButton("Reset Password");
        resetBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        resetBtn.addActionListener(e -> {
            String user    = userField.getText().trim();
            String answer  = answerField.getText().trim();
            String newPass = new String(newPassField.getPassword());
            String confirm = new String(confirmField.getPassword());

            if (answer.isBlank() || newPass.isBlank()) {
                statusLabel.setText("All fields are required."); return;
            }
            if (!newPass.equals(confirm)) {
                statusLabel.setText("Passwords do not match."); return;
            }
            if (newPass.length() < 4) {
                statusLabel.setText("Password must be at least 4 characters."); return;
            }

            boolean ok = auth.resetWithSecurityAnswer(user, answer, newPass);
            if (ok) {
                statusLabel.setForeground(Theme.SUCCESS);
                statusLabel.setText("Password reset successfully! You may now log in.");
                answerField.setText(""); newPassField.setText(""); confirmField.setText("");
            } else {
                statusLabel.setForeground(Theme.DANGER);
                statusLabel.setText("Incorrect answer. Please try again.");
            }
        });

        addRow(p, "Username",         userField);
        p.add(Box.createVerticalStrut(6));
        p.add(lookupBtn);
        p.add(Box.createVerticalStrut(12));
        addRow(p, "Security Question", questionLabel);
        addRow(p, "Your Answer",       answerField);
        addRow(p, "New Password",      newPassField);
        addRow(p, "Confirm Password",  confirmField);
        p.add(Box.createVerticalStrut(8));
        p.add(statusLabel);
        p.add(Box.createVerticalStrut(8));
        p.add(resetBtn);
        return p;
    }

    // ── Tab 2: Admin Reset ────────────────────────────────────────────────────

    private JPanel buildAdminResetPanel() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Theme.CARD_BG);
        p.setBorder(new EmptyBorder(20, 8, 8, 8));

        JLabel info = UIUtils.subLabel("Admin can reset any user's password. Enter admin credentials to proceed.");
        info.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField adminField  = UIUtils.textField("Admin username");
        adminField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        adminField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPasswordField adminPass = UIUtils.passwordField("Admin password");
        adminPass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        adminPass.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField targetField = UIUtils.textField("Username to reset");
        targetField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        targetField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPasswordField newPass1 = UIUtils.passwordField("New password for target user");
        newPass1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        newPass1.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPasswordField newPass2 = UIUtils.passwordField("Confirm new password");
        newPass2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        newPass2.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel statusLabel = new JLabel(" ");
        statusLabel.setFont(Theme.FONT_SMALL);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton resetBtn = UIUtils.primaryButton("Reset User Password");
        resetBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        resetBtn.addActionListener(e -> {
            String admin  = adminField.getText().trim();
            String ap     = new String(adminPass.getPassword());
            String target = targetField.getText().trim();
            String np1    = new String(newPass1.getPassword());
            String np2    = new String(newPass2.getPassword());

            if (admin.isBlank() || ap.isBlank() || target.isBlank() || np1.isBlank()) {
                statusLabel.setForeground(Theme.DANGER);
                statusLabel.setText("All fields are required."); return;
            }
            if (!np1.equals(np2)) {
                statusLabel.setForeground(Theme.DANGER);
                statusLabel.setText("New passwords do not match."); return;
            }
            if (np1.length() < 4) {
                statusLabel.setForeground(Theme.DANGER);
                statusLabel.setText("Password must be at least 4 characters."); return;
            }

            boolean ok = auth.adminReset(admin, ap, target, np1);
            if (ok) {
                statusLabel.setForeground(Theme.SUCCESS);
                statusLabel.setText("Password for '" + target + "' reset successfully.");
                adminPass.setText(""); newPass1.setText(""); newPass2.setText("");
            } else {
                statusLabel.setForeground(Theme.DANGER);
                statusLabel.setText("Admin authentication failed or target user not found.");
            }
        });

        p.add(info);
        p.add(Box.createVerticalStrut(12));
        addRow(p, "Admin Username",    adminField);
        addRow(p, "Admin Password",    adminPass);
        addRow(p, "Target Username",   targetField);
        addRow(p, "New Password",      newPass1);
        addRow(p, "Confirm Password",  newPass2);
        p.add(Box.createVerticalStrut(8));
        p.add(statusLabel);
        p.add(Box.createVerticalStrut(8));
        p.add(resetBtn);
        return p;
    }

    private void addRow(JPanel p, String label, JComponent field) {
        JLabel lbl = UIUtils.fieldLabel(label);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(lbl);
        p.add(Box.createVerticalStrut(4));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(field);
        p.add(Box.createVerticalStrut(10));
    }
}
