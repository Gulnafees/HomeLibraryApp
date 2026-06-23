package library.dialogs;

import library.models.Person;
import library.services.AuthService;
import library.utils.Theme;
import library.utils.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;

/**
 * Premium login dialog with book‑themed illustration side panel.
 * Shown before the main window appears.
 */
public class LoginDialog extends JDialog {

    private final AuthService auth;
    private Person loggedInUser;
    private String loggedInUsername;
    private boolean loginSuccess = false;

    private JTextField usernameField;
    private JPasswordField passwordField;
    private JLabel errorLabel;
    private char passwordEchoChar = '\u2022';

    public LoginDialog(Frame owner, AuthService auth) {
        super(owner, "Login – Home Library", true);
        this.auth = auth;
        setUndecorated(true);
        setSize(820, 540);
        setLocationRelativeTo(null);
        setResizable(false);
        buildUI();
    }

    // ── Build ─────────────────────────────────────────────────────────────────

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.CARD_BG);
        // Subtle rounded border for the dialog itself
        root.setBorder(BorderFactory.createLineBorder(Theme.CARD_BORDER, 1));
        setContentPane(root);

        root.add(buildIllustrationPanel(), BorderLayout.WEST);
        root.add(buildFormPanel(), BorderLayout.CENTER);
    }

    /** Left side – dark navy decorative panel. */
    private JPanel buildIllustrationPanel() {
        JPanel panel = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Background gradient
                GradientPaint gp = new GradientPaint(0, 0, new Color(0x0f172a),
                        getWidth(), getHeight(), new Color(0x1e3a6e));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());

                // Decorative circles
                g2.setColor(new Color(59, 130, 246, 25));
                g2.fillOval(-40, -40, 260, 260);
                g2.setColor(new Color(59, 130, 246, 15));
                g2.fillOval(60, getHeight() - 200, 280, 280);

                // Book stack illustration (simple geometric)
                drawBookStack(g2, getWidth() / 2, getHeight() / 2 - 30);

                g2.dispose();
            }

            private void drawBookStack(Graphics2D g2, int cx, int cy) {
                Color[] spines = {
                    new Color(0x3b82f6), new Color(0x8b5cf6),
                    new Color(0x22c55e), new Color(0xf59e0b)
                };
                int bookW = 18, bookH = 90;
                int startX = cx - (spines.length * (bookW + 5)) / 2;

                for (int i = 0; i < spines.length; i++) {
                    int x = startX + i * (bookW + 5);
                    int y = cy - bookH / 2 + (i % 2 == 0 ? 0 : 6);
                    g2.setColor(spines[i]);
                    g2.fillRoundRect(x, y, bookW, bookH, 4, 4);
                    g2.setColor(spines[i].darker());
                    g2.drawRoundRect(x, y, bookW, bookH, 4, 4);
                    // Page lines
                    g2.setColor(new Color(255, 255, 255, 60));
                    for (int l = 1; l < 5; l++) {
                        g2.drawLine(x + 3, y + l * (bookH / 5), x + bookW - 3, y + l * (bookH / 5));
                    }
                }
            }
        };
        panel.setPreferredSize(new Dimension(320, 0));
        panel.setLayout(new BorderLayout());

        // Text overlay
        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);
        text.setBorder(new EmptyBorder(40, 32, 40, 32));

        JLabel title = new JLabel("<html><div style='color:white;font-size:20px;"
                + "font-weight:bold;'>نفیس اللہ<br>کتب خانہ</div></html>");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        title.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        JLabel sub = new JLabel("<html><span style='color:#94a3b8;font-size:12px;'>"
                + "Nafees Ullah Home Library<br>Management System</span></html>");
        sub.setFont(Theme.FONT_BODY);
        sub.setForeground(Theme.SIDEBAR_TEXT);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel hint = new JLabel("<html><div style='color:#475569;font-size:11px;"
                + "margin-top:60px;'>"
                + "<b>Setup note:</b><br>Default demo accounts are listed in the README.<br>"
                + "Create your own accounts or change passwords after first sign-in.</div></html>");
        hint.setFont(Theme.FONT_SMALL);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);

        text.add(Box.createVerticalGlue());
        text.add(title);
        text.add(Box.createVerticalStrut(8));
        text.add(sub);
        text.add(Box.createVerticalGlue());
        text.add(hint);

        panel.add(text, BorderLayout.CENTER);
        return panel;
    }

    /** Right side – login form. */
    private JPanel buildFormPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(Theme.CARD_BG);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Theme.CARD_BG);
        form.setBorder(new EmptyBorder(10, 48, 10, 48));
        form.setPreferredSize(new Dimension(400, 420));

        // Close button (top-right)
        JButton closeBtn = new JButton("✕");
        closeBtn.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        closeBtn.setForeground(Theme.TEXT_MUTED);
        closeBtn.setContentAreaFilled(false);
        closeBtn.setBorderPainted(false);
        closeBtn.setFocusPainted(false);
        closeBtn.setMargin(new Insets(0, 10, 0, 10));
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> { loginSuccess = false; dispose(); });

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topBar.setBackground(Theme.CARD_BG);
        topBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        topBar.add(closeBtn);

        // Title
        JLabel welcome = new JLabel("Welcome back");
        welcome.setFont(Theme.FONT_TITLE);
        welcome.setForeground(Theme.TEXT_PRIMARY);
        welcome.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Sign in to your library");
        sub.setFont(Theme.FONT_BODY);
        sub.setForeground(Theme.TEXT_SECONDARY);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Username
        JLabel userLabel = UIUtils.fieldLabel("Username");
        userLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        usernameField = UIUtils.textField("Enter your username");
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        usernameField.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Password
        JLabel passLabel = UIUtils.fieldLabel("Password");
        passLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordField = UIUtils.passwordField("Enter your password");
        passwordEchoChar = passwordField.getEchoChar();
        if (passwordEchoChar == 0) passwordEchoChar = '•';
        passwordField.setEchoChar(passwordEchoChar);
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton showHideBtn = new JButton("Show");
        showHideBtn.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        showHideBtn.setForeground(Theme.ACCENT);
        showHideBtn.setFocusPainted(false);
        showHideBtn.setContentAreaFilled(false);
        showHideBtn.setBorderPainted(false);
        showHideBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        showHideBtn.addActionListener(e -> togglePasswordVisibility(showHideBtn));

        JPanel passwordRow = new JPanel(new BorderLayout(8, 0));
        passwordRow.setOpaque(false);
        passwordRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordRow.add(passwordField, BorderLayout.CENTER);
        passwordRow.add(showHideBtn, BorderLayout.EAST);

        // Forgot password link
        JButton forgotBtn = new JButton("Forgot password?");
        forgotBtn.setFont(Theme.FONT_SMALL);
        forgotBtn.setForeground(Theme.ACCENT);
        forgotBtn.setContentAreaFilled(false);
        forgotBtn.setBorderPainted(false);
        forgotBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        forgotBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        forgotBtn.addActionListener(e -> showForgotPassword());

        // Error label
        errorLabel = new JLabel(" ");
        errorLabel.setFont(Theme.FONT_SMALL);
        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Login button
        JButton loginBtn = UIUtils.primaryButton("Sign In  →");
        loginBtn.setFont(Theme.FONT_SUBHEAD);
        loginBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        loginBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginBtn.addActionListener(e -> attemptLogin());

        // Enter key triggers login
        KeyAdapter enterKey = new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) attemptLogin();
            }
        };
        usernameField.addKeyListener(enterKey);
        passwordField.addKeyListener(enterKey);

        // Assemble form
        form.add(topBar);
        form.add(Box.createVerticalStrut(20));
        form.add(welcome);
        form.add(Box.createVerticalStrut(4));
        form.add(sub);
        form.add(Box.createVerticalStrut(32));
        form.add(userLabel);
        form.add(Box.createVerticalStrut(6));
        form.add(usernameField);
        form.add(Box.createVerticalStrut(16));
        form.add(passLabel);
        form.add(Box.createVerticalStrut(6));
        form.add(passwordRow);
        form.add(Box.createVerticalStrut(4));
        form.add(forgotBtn);
        form.add(Box.createVerticalStrut(8));
        form.add(errorLabel);
        form.add(Box.createVerticalStrut(12));
        form.add(loginBtn);

        outer.add(form);
        return outer;
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    private void attemptLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        errorLabel.setText(" ");

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please enter both username and password.");
            shake();
            return;
        }

        Person user = auth.authenticate(username, password);
        if (user != null) {
            loggedInUser     = user;
            loggedInUsername = username;
            loginSuccess     = true;
            dispose();
        } else {
            errorLabel.setText("Incorrect username or password. Please try again.");
            passwordField.setText("");
            shake();
        }
    }

    private void showForgotPassword() {
        ForgotPasswordDialog fpd = new ForgotPasswordDialog(this, auth);
        fpd.setVisible(true);
    }

    /** Gives the dialog a brief shake animation on failed login. */
    private void shake() {
        Point orig = getLocation();
        Timer t = new Timer(30, null);
        int[] offsets = {-8, 8, -6, 6, -4, 4, -2, 2, 0};
        int[] idx = {0};
        t.addActionListener(e -> {
            if (idx[0] < offsets.length) {
                setLocation(orig.x + offsets[idx[0]], orig.y);
                idx[0]++;
            } else {
                setLocation(orig);
                ((Timer) e.getSource()).stop();
            }
        });
        t.start();
    }

    private void togglePasswordVisibility(JButton toggleBtn) {
        boolean showing = passwordField.getEchoChar() == 0;
        if (showing) {
            passwordField.setEchoChar(passwordEchoChar);
            toggleBtn.setText("Show");
            toggleBtn.setForeground(Theme.ACCENT);
        } else {
            passwordField.setEchoChar((char) 0);
            toggleBtn.setText("Hide");
            toggleBtn.setForeground(Theme.TEXT_SECONDARY);
        }
        passwordField.requestFocusInWindow();
    }

    // ── Result ────────────────────────────────────────────────────────────────

    public boolean isLoggedIn()     { return loginSuccess; }
    public Person getUser()         { return loggedInUser; }
    public String getUsername()     { return loggedInUsername; }
}
