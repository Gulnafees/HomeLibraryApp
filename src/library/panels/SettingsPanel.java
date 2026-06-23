package library.panels;

import library.services.AuthService;
import library.services.LibraryManager;
import library.utils.FileUtil;
import library.utils.Theme;
import library.utils.UIUtils;
import library.utils.UpdateChecker;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.prefs.Preferences;

/**
 * Settings panel.
 * Sections: Appearance · Backup & Restore · Import & Share · Security · Updates · About
 */
public class SettingsPanel extends JPanel {

    private final LibraryManager manager;
    private final AuthService auth;
    private final String username;
    private final Path booksFile;
    private final Runnable onThemeChange;
    private final Preferences prefs = Preferences.userNodeForPackage(SettingsPanel.class);

    private static final String KEY_DARK = "darkMode";
    private static final String KEY_FONT = "fontSizeIndex";
    private static final String KEY_UPDATE_URL = "updateServerUrl";
    private static final String KEY_AUTO_UPDATE = "autoCheckUpdates";
    private static final String KEY_LAST_CHECK = "lastUpdateChecked";

    private JTextField updateUrlField;
    private JCheckBox autoUpdateCheck;
    private JLabel currentVersionValue;
    private JLabel lastCheckedValue;
    private JLabel updateStatusLabel;
    private JTextArea changelogArea;

    public SettingsPanel(LibraryManager manager, AuthService auth,
                         String username, Path booksFile, Runnable onThemeChange) {
        this.manager = manager;
        this.auth = auth;
        this.username = username;
        this.booksFile = booksFile;
        this.onThemeChange = onThemeChange;
        setLayout(new BorderLayout());
        setBackground(Theme.CONTENT_BG);
        buildUI();
    }

    private void buildUI() {
        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(24, 28, 24, 28));

        root.add(UIUtils.pageHeader("Settings",
                "Configure appearance, backup, sharing, security and updates"));
        root.add(Box.createVerticalStrut(16));
        root.add(aligned(buildAppearanceCard()));
        root.add(Box.createVerticalStrut(16));
        root.add(aligned(buildBackupCard()));
        root.add(Box.createVerticalStrut(16));
        root.add(aligned(buildSharingCard()));
        root.add(Box.createVerticalStrut(16));
        root.add(aligned(buildSecurityCard()));
        root.add(Box.createVerticalStrut(16));
        root.add(aligned(buildUpdatesCard()));
        root.add(Box.createVerticalStrut(16));
        root.add(aligned(buildAboutCard()));

        JScrollPane scroll = new JScrollPane(root);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.CONTENT_BG);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        add(scroll, BorderLayout.CENTER);
    }

    // ── Appearance ────────────────────────────────────────────────────────────

    private JPanel buildAppearanceCard() {
        JPanel card = sectionCard("Appearance");

        JPanel themeRow = settingRow(card, "Color Theme", "Switch between Light and Dark mode");
        JToggleButton darkToggle = new JToggleButton(Theme.isDark ? "Dark Mode" : "Light Mode");
        darkToggle.setSelected(Theme.isDark);
        darkToggle.setFont(Theme.FONT_BODY);
        darkToggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        darkToggle.setFocusPainted(false);
        darkToggle.addActionListener(e -> {
            Theme.apply(darkToggle.isSelected());
            prefs.putBoolean(KEY_DARK, darkToggle.isSelected());
            darkToggle.setText(Theme.isDark ? "Dark Mode" : "Light Mode");
            if (onThemeChange != null) onThemeChange.run();
        });
        themeRow.add(darkToggle, BorderLayout.EAST);

        JPanel fontRow = settingRow(card, "Font Size", "Adjust base text size (restart required)");
        JComboBox<String> sizeBox = UIUtils.comboBox(
            new String[]{"Small (11px)", "Normal (13px)", "Large (15px)", "Extra Large (17px)"});
        sizeBox.setSelectedIndex(Math.max(0, Math.min(3, prefs.getInt(KEY_FONT, 1))));
        sizeBox.setPreferredSize(new Dimension(180, 36));
        sizeBox.addActionListener(e -> {
            prefs.putInt(KEY_FONT, sizeBox.getSelectedIndex());
            JOptionPane.showMessageDialog(this,
                "Font size is saved and will apply after restarting the app.",
                "Restart Required", JOptionPane.INFORMATION_MESSAGE);
        });
        fontRow.add(sizeBox, BorderLayout.EAST);
        return card;
    }

    // ── Backup ────────────────────────────────────────────────────────────────

    private JPanel buildBackupCard() {
        JPanel card = sectionCard("Backup & Restore");

        JPanel backupRow = settingRow(card, "Backup Data",
                "Create a timestamped ZIP backup into the backup/ folder");
        JButton backupBtn = UIUtils.primaryButton("Create Backup");
        backupBtn.addActionListener(e -> {
            try {
                Path zip = FileUtil.createBackup();
                JOptionPane.showMessageDialog(this,
                    "Backup created:\n" + zip.toAbsolutePath(),
                    "Backup Complete", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                    "Backup failed:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        backupRow.add(backupBtn, BorderLayout.EAST);

        JPanel restoreRow = settingRow(card, "Restore Data",
                "Restore from a previous ZIP backup (overwrites current data)");
        JButton restoreBtn = UIUtils.warningButton("Restore Backup");
        restoreBtn.addActionListener(e -> {
            int ok = JOptionPane.showConfirmDialog(this,
                "Restoring will overwrite all current data. Continue?",
                "Confirm Restore", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ok != JOptionPane.YES_OPTION) return;
            JFileChooser fc = new JFileChooser("backup");
            fc.setDialogTitle("Select Backup ZIP");
            fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("ZIP files", "zip"));
            File latest = FileUtil.latestBackup();
            if (latest != null) fc.setSelectedFile(latest);
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    FileUtil.restoreBackup(fc.getSelectedFile().toPath());
                    if (booksFile.toFile().exists()) manager.loadFromFile(booksFile);
                    JOptionPane.showMessageDialog(this,
                        "Backup restored. Restart the app to see all changes.",
                        "Done", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this,
                        "Restore failed:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        restoreRow.add(restoreBtn, BorderLayout.EAST);

        File lb = FileUtil.latestBackup();
        JLabel lastLbl = UIUtils.subLabel(lb == null ? "No backups yet" : "Latest backup: " + lb.getName());
        lastLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(Box.createVerticalStrut(4));
        card.add(lastLbl);
        return card;
    }

    // ── Import / Share ────────────────────────────────────────────────────────

    private JPanel buildSharingCard() {
        JPanel card = sectionCard("Import & Share");

        JPanel exportRow = settingRow(card, "Export Shared Bundle",
                "Save books-only data as a portable TSV bundle");
        JButton exportBtn = UIUtils.primaryButton("Export Bundle");
        exportBtn.addActionListener(e -> exportBundle());
        exportRow.add(exportBtn, BorderLayout.EAST);

        JPanel importRow = settingRow(card, "Import Bundle",
                "Merge or replace from TSV, CSV, TXT, JSON, or a ZIP backup");
        JButton importBtn = UIUtils.secondaryButton("Import Bundle");
        importBtn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.INPUT_BORDER), new EmptyBorder(7, 14, 7, 14)));
        importBtn.addActionListener(e -> importBundle());
        importRow.add(importBtn, BorderLayout.EAST);

        JLabel note = UIUtils.subLabel(
            "Tip: import local TSV/CSV/TXT/JSON files, or restore a ZIP backup. Shared text files can be opened through Google Drive, Dropbox, or any direct download link.");
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(Box.createVerticalStrut(4));
        card.add(note);
        return card;
    }

    // ── Security ──────────────────────────────────────────────────────────────

    private JPanel buildSecurityCard() {
        JPanel card = sectionCard("Security");

        JPanel cpRow = settingRow(card, "Change Password", "Update your login password");
        JButton cpBtn = UIUtils.primaryButton("Change Password");
        cpBtn.addActionListener(e -> showChangePassword());
        cpRow.add(cpBtn, BorderLayout.EAST);

        JPanel sqRow = settingRow(card, "Security Question",
                "Set a question for offline password recovery");
        JButton sqBtn = UIUtils.secondaryButton("Set Security Question");
        sqBtn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.INPUT_BORDER), new EmptyBorder(7, 14, 7, 14)));
        sqBtn.addActionListener(e -> showSetSecurityQuestion());
        sqRow.add(sqBtn, BorderLayout.EAST);
        return card;
    }

    // ── Updates Card ──────────────────────────────────────────────────────────

    private JPanel buildUpdatesCard() {
        UIUtils.RoundedCard card = new UIUtils.RoundedCard(12);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 20, 20, 20));

        JLabel heading = UIUtils.sectionTitle("Updates");
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.setBorder(new EmptyBorder(0, 0, 14, 0));
        card.add(heading);

        JPanel banner = new JPanel(new BorderLayout(16, 0));
        banner.setBackground(Theme.ACCENT_LIGHT);
        banner.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.ACCENT_LIGHT, 1),
            new EmptyBorder(14, 18, 14, 18)));
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));

        currentVersionValue = new JLabel("v" + UpdateChecker.CURRENT_VERSION);
        currentVersionValue.setFont(Theme.FONT_TITLE);
        currentVersionValue.setForeground(Theme.ACCENT);
        currentVersionValue.setPreferredSize(new Dimension(110, 40));

        JPanel verInfo = new JPanel(new BorderLayout(0, 3));
        verInfo.setBackground(Theme.ACCENT_LIGHT);
        JLabel appName = new JLabel("Nafees Ullah Home Library");
        appName.setFont(Theme.FONT_SUBHEAD);
        appName.setForeground(Theme.TEXT_PRIMARY);
        JLabel repoLbl = UIUtils.subLabel("GitHub release or manifest URL");
        verInfo.add(appName, BorderLayout.CENTER);
        verInfo.add(repoLbl, BorderLayout.SOUTH);

        JLabel installedBadge = UIUtils.infoBadge("Installed");
        banner.add(currentVersionValue, BorderLayout.WEST);
        banner.add(verInfo, BorderLayout.CENTER);
        banner.add(installedBadge, BorderLayout.EAST);
        card.add(banner);

        card.add(Box.createVerticalStrut(14));

        JPanel urlRow = settingRow(card, "Update Server URL",
            "Paste a GitHub Releases API URL or a direct JSON manifest URL");
        updateUrlField = UIUtils.textField("https://api.github.com/repos/<user>/<repo>/releases/latest");
        updateUrlField.setText(prefs.get(KEY_UPDATE_URL, ""));
        updateUrlField.setPreferredSize(new Dimension(420, 36));
        updateUrlField.addActionListener(e -> saveUpdateSettings());
        updateUrlField.addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) { saveUpdateSettings(); }
        });
        urlRow.add(updateUrlField, BorderLayout.EAST);

        JPanel autoRow = settingRow(card, "Automatically check for updates",
            "Check for a newer release when the app opens");
        autoUpdateCheck = new JCheckBox();
        autoUpdateCheck.setSelected(prefs.getBoolean(KEY_AUTO_UPDATE, false));
        autoUpdateCheck.setOpaque(false);
        autoUpdateCheck.addActionListener(e -> saveUpdateSettings());
        autoRow.add(autoUpdateCheck, BorderLayout.EAST);

        JPanel checkedRow = settingRow(card, "Last Checked",
            "When update checks last ran successfully or attempted to run");
        lastCheckedValue = new JLabel(formatLastChecked(prefs.get(KEY_LAST_CHECK, "Never")));
        lastCheckedValue.setFont(Theme.FONT_BODY.deriveFont(Font.BOLD));
        lastCheckedValue.setForeground(Theme.TEXT_PRIMARY);
        checkedRow.add(lastCheckedValue, BorderLayout.EAST);

        JPanel actionRow = new JPanel(new BorderLayout(16, 0));
        actionRow.setOpaque(false);
        actionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        actionRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));

        updateStatusLabel = new JLabel(" ");
        updateStatusLabel.setFont(Theme.FONT_SMALL);
        updateStatusLabel.setForeground(Theme.TEXT_MUTED);

        JButton downloadBtn = UIUtils.primaryButton("Download & Install");
        downloadBtn.setVisible(false);

        JButton checkBtn = buildCheckButton();
        checkBtn.addActionListener(e -> {
            saveUpdateSettings();
            runUpdateCheck(checkBtn, downloadBtn);
        });

        JPanel leftBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftBtns.setOpaque(false);
        leftBtns.add(checkBtn);
        leftBtns.add(downloadBtn);

        actionRow.add(leftBtns, BorderLayout.WEST);
        actionRow.add(updateStatusLabel, BorderLayout.CENTER);
        card.add(Box.createVerticalStrut(8));
        card.add(actionRow);

        card.add(Box.createVerticalStrut(10));
        JLabel note = UIUtils.subLabel("Recommended for GitHub: upload the installer or ZIP asset, then paste the release API URL here.");
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(note);

        card.add(Box.createVerticalStrut(10));
        JLabel changelogLabel = UIUtils.fieldLabel("Latest changelog");
        changelogLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(changelogLabel);
        card.add(Box.createVerticalStrut(4));

        changelogArea = new JTextArea(6, 20);
        changelogArea.setEditable(false);
        changelogArea.setLineWrap(true);
        changelogArea.setWrapStyleWord(true);
        changelogArea.setFont(Theme.FONT_BODY);
        changelogArea.setBackground(Theme.INPUT_BG);
        changelogArea.setForeground(Theme.TEXT_PRIMARY);
        changelogArea.setBorder(new EmptyBorder(10, 12, 10, 12));
        changelogArea.setText("No changelog loaded yet.");

        JScrollPane notesScroll = new JScrollPane(changelogArea);
        notesScroll.setBorder(new UIUtils.RoundedBorder(Theme.INPUT_BORDER, 8));
        notesScroll.getViewport().setBackground(Theme.INPUT_BG);
        notesScroll.setPreferredSize(new Dimension(0, 150));
        card.add(notesScroll);

        SwingUtilities.invokeLater(() -> {
            String configuredUrl = updateUrlField.getText().trim();
            if (!configuredUrl.isBlank() && autoUpdateCheck.isSelected()) {
                runUpdateCheck(checkBtn, downloadBtn);
            } else if (configuredUrl.isBlank()) {
                updateStatusLabel.setForeground(Theme.WARNING);
                updateStatusLabel.setText("No update server configured yet.");
                changelogArea.setText(
                    "Paste your update URL above to enable one-click updates.\n" +
                    "GitHub option: use the releases/latest API endpoint.\n" +
                    "Custom option: use a public JSON manifest with version, notes, and downloadUrl."
                );
            }
        });

        return card;
    }

    /** Dark styled "Check for Updates" button. */
    private JButton buildCheckButton() {
        JButton btn = new JButton("  \u21BB  Check Now") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = new Color(0x1e293b);
                Color paint = !isEnabled()            ? Theme.TEXT_MUTED
                            : getModel().isPressed()  ? base.darker()
                            : getModel().isRollover() ? new Color(0x2d3f5e)
                            : base;
                g2.setColor(paint);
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
        btn.setBorder(new EmptyBorder(10, 22, 10, 22));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    /** Runs the update check on a background thread via SwingWorker. */
    private void runUpdateCheck(JButton checkBtn, JButton downloadBtn) {
        String updateUrl = updateUrlField.getText().trim();
        checkBtn.setEnabled(false);
        checkBtn.setText("  \u21BB  Checking…");
        updateStatusLabel.setForeground(Theme.TEXT_MUTED);
        updateStatusLabel.setText("Connecting to update server…");
        downloadBtn.setVisible(false);
        changelogArea.setText("Checking for updates...");

        new SwingWorker<UpdateChecker.UpdateInfo, Void>() {
            @Override protected UpdateChecker.UpdateInfo doInBackground() {
                return UpdateChecker.check(updateUrl);
            }

            @Override protected void done() {
                prefs.put(KEY_LAST_CHECK, nowStamp());
                lastCheckedValue.setText(formatLastChecked(prefs.get(KEY_LAST_CHECK, "Never")));

                try {
                    UpdateChecker.UpdateInfo info = get();
                    if (info.hasError()) {
                        updateStatusLabel.setForeground(Theme.DANGER);
                        updateStatusLabel.setText("✕  " + info.error);
                        changelogArea.setText(info.error);
                    } else if (info.updateAvailable) {
                        updateStatusLabel.setForeground(Theme.ACCENT);
                        updateStatusLabel.setText("↑  Version " + info.latestVersion + " is available — " + info.releaseName);
                        changelogArea.setText(info.releaseNotes == null || info.releaseNotes.isBlank()
                            ? "No release notes were provided for this update."
                            : info.releaseNotes);

                        downloadBtn.setVisible(true);
                        for (var al : downloadBtn.getActionListeners()) downloadBtn.removeActionListener(al);
                        downloadBtn.addActionListener(ev -> downloadAndLaunchUpdate(info));
                    } else {
                        updateStatusLabel.setForeground(Theme.SUCCESS);
                        updateStatusLabel.setText("✓  You have the latest version (v" + UpdateChecker.CURRENT_VERSION + ")");
                        changelogArea.setText(info.releaseNotes == null || info.releaseNotes.isBlank()
                            ? "Your app is up to date."
                            : info.releaseNotes);
                    }
                } catch (Exception ex) {
                    updateStatusLabel.setForeground(Theme.DANGER);
                    updateStatusLabel.setText("✕  Check failed: " + ex.getMessage());
                    changelogArea.setText(ex.getMessage());
                }

                checkBtn.setEnabled(true);
                checkBtn.setText("  \u21BB  Check Now");
            }
        }.execute();
    }

    private void downloadAndLaunchUpdate(UpdateChecker.UpdateInfo info) {
        updateStatusLabel.setForeground(Theme.TEXT_MUTED);
        updateStatusLabel.setText("↻  Downloading update…");
        new SwingWorker<Path, Void>() {
            @Override protected Path doInBackground() throws Exception {
                return UpdateChecker.downloadUpdate(info);
            }

            @Override protected void done() {
                try {
                    Path file = get();
                    updateStatusLabel.setForeground(Theme.SUCCESS);
                    updateStatusLabel.setText("✓  Downloaded: " + file.getFileName());
                    try {
                        UpdateChecker.launchDownloaded(file);
                        JOptionPane.showMessageDialog(SettingsPanel.this,
                            "The update was downloaded and launched.\n\nSaved at:\n" + file.toAbsolutePath(),
                            "Update Ready", JOptionPane.INFORMATION_MESSAGE);
                    } catch (Exception launchEx) {
                        JOptionPane.showMessageDialog(SettingsPanel.this,
                            "The update was downloaded to:\n" + file.toAbsolutePath() +
                            "\n\n" + launchEx.getMessage(),
                            "Download Complete", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ex) {
                    updateStatusLabel.setForeground(Theme.DANGER);
                    updateStatusLabel.setText("✕  Download failed: " + ex.getMessage());
                    changelogArea.setText(ex.getMessage());
                }
            }
        }.execute();
    }

    private void saveUpdateSettings() {
        if (updateUrlField != null) {
            prefs.put(KEY_UPDATE_URL, updateUrlField.getText().trim());
        }
        if (autoUpdateCheck != null) {
            prefs.putBoolean(KEY_AUTO_UPDATE, autoUpdateCheck.isSelected());
        }
    }

    private String nowStamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    private String formatLastChecked(String value) {
        return value == null || value.isBlank() ? "Never" : value;
    }


    private void exportBundle() {
        JFileChooser fc = new JFileChooser(".");
        fc.setDialogTitle("Export Library Bundle");
        fc.setSelectedFile(new File("library_bundle.tsv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File out = fc.getSelectedFile();
        try {
            if (!out.getName().toLowerCase().endsWith(".tsv") && !out.getName().toLowerCase().endsWith(".txt")) {
                out = new File(out.getParentFile(), out.getName() + ".tsv");
            }
            Files.writeString(out.toPath(), manager.exportBooksBundle(), StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(this,
                "Library bundle exported to:\n" + out.getAbsolutePath(),
                "Export Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Export failed:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void importBundle() {
        String[] choices = {"Merge", "Replace", "Cancel"};
        int choice = JOptionPane.showOptionDialog(this,
            "Import a library bundle or restore a ZIP backup.",
            "Import Bundle", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
            null, choices, choices[0]);
        if (choice == 2 || choice == JOptionPane.CLOSED_OPTION) return;

        boolean replace = choice == 1;
        try {
            Object[] sourceChoices = {"Paste URL", "Choose File", "Cancel"};
            int source = JOptionPane.showOptionDialog(this,
                "Where is the shared bundle?",
                "Import Source", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, sourceChoices, sourceChoices[0]);
            if (source == 2 || source == JOptionPane.CLOSED_OPTION) return;

            if (source == 0) {
                String url = JOptionPane.showInputDialog(this,
                    "Paste a direct download link or Google Drive share link:");
                if (url == null || url.isBlank()) return;
                String resolved = resolveSharedUrl(url.trim());
                if (looksLikeZip(resolved)) {
                    Path tmp = downloadBinaryFromUrl(resolved, ".zip");
                    try {
                        FileUtil.restoreBackup(tmp);
                        if (Files.exists(booksFile)) manager.loadFromFile(booksFile);
                        manager.saveToFile(booksFile);
                    } finally {
                        Files.deleteIfExists(tmp);
                    }
                    JOptionPane.showMessageDialog(this,
                        "ZIP backup restored and library reloaded.",
                        "Import Complete", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }

                String text = downloadTextFromUrl(resolved);
                int imported = manager.importBooksBundle(text, replace);
                manager.saveToFile(booksFile);
                JOptionPane.showMessageDialog(this,
                    imported + " books imported/updated successfully.",
                    "Import Complete", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            JFileChooser fc = new JFileChooser(".");
            fc.setDialogTitle("Choose Bundle File");
            fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Library files (*.tsv, *.csv, *.txt, *.json, *.zip)",
                "tsv", "csv", "txt", "json", "zip"));
            if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
            File file = fc.getSelectedFile();
            String name = file.getName().toLowerCase(Locale.ROOT);

            if (name.endsWith(".zip")) {
                FileUtil.restoreBackup(file.toPath());
                if (Files.exists(booksFile)) manager.loadFromFile(booksFile);
                manager.saveToFile(booksFile);
                JOptionPane.showMessageDialog(this,
                    "ZIP backup restored and library reloaded.",
                    "Import Complete", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            String text = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            int imported = manager.importBooksBundle(text, replace);
            manager.saveToFile(booksFile);
            JOptionPane.showMessageDialog(this,
                imported + " books imported/updated successfully.",
                "Import Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Import failed:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String downloadTextFromUrl(String urlStr) throws IOException {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestProperty("User-Agent", "HomeLibraryApp/" + UpdateChecker.CURRENT_VERSION);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append(System.lineSeparator());
            }
            return sb.toString();
        }
    }

    private Path downloadBinaryFromUrl(String urlStr, String suffix) throws IOException {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestProperty("User-Agent", "HomeLibraryApp/" + UpdateChecker.CURRENT_VERSION);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        Path tmp = Files.createTempFile("homelibrary_import_", suffix);
        try (InputStream in = conn.getInputStream(); OutputStream out = Files.newOutputStream(tmp, StandardOpenOption.TRUNCATE_EXISTING)) {
            in.transferTo(out);
        }
        return tmp;
    }

    private boolean looksLikeZip(String url) {
        if (url == null) return false;
        String lower = url.toLowerCase(Locale.ROOT);
        return lower.endsWith(".zip") || lower.contains(".zip?") || lower.contains(".zip&");
    }

    private String resolveSharedUrl(String url) {

        if (url.contains("drive.google.com")) {
            String id = extractDriveFileId(url);
            if (id != null) return "https://drive.google.com/uc?export=download&id=" + id;
        }
        return url;
    }

    private String extractDriveFileId(String url) {
        int idx = url.indexOf("/d/");
        if (idx >= 0) {
            idx += 3;
            int end = url.indexOf('/', idx);
            if (end < 0) end = url.indexOf('?', idx);
            if (end < 0) end = url.length();
            return url.substring(idx, end);
        }
        idx = url.indexOf("id=");
        if (idx >= 0) {
            idx += 3;
            int end = url.indexOf('&', idx);
            if (end < 0) end = url.length();
            return url.substring(idx, end);
        }
        return null;
    }

    // ── About ─────────────────────────────────────────────────────────────────

    private JPanel buildAboutCard() {
        JPanel card = sectionCard("About");

        JLabel title = new JLabel("نفیس اللہ کتب خانہ  —  Home Library Management System");
        title.setFont(Theme.FONT_SUBHEAD);
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel ver = UIUtils.subLabel(
            "Version " + UpdateChecker.CURRENT_VERSION +
            "  •  Java Swing  •  100% Offline  •  Windows");
        ver.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel info = UIUtils.subLabel(
            "Data stored in your user profile folder (.homelibrary). Covers and PDFs are saved there too.");
        info.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel copy = UIUtils.subLabel("© 2025 Nafees Ullah Library System");
        copy.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(title);
        card.add(Box.createVerticalStrut(6));
        card.add(ver);
        card.add(Box.createVerticalStrut(4));
        card.add(info);
        card.add(Box.createVerticalStrut(8));
        card.add(copy);
        return card;
    }

    // ── Shared helpers ────────────────────────────────────────────────────────

    private JPanel settingRow(JPanel card, String title, String desc) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(Theme.CARD_BG);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        JPanel labels = new JPanel(new BorderLayout(0, 2));
        labels.setBackground(Theme.CARD_BG);
        JLabel tl = new JLabel(title);
        tl.setFont(Theme.FONT_BODY.deriveFont(Font.BOLD));
        tl.setForeground(Theme.TEXT_PRIMARY);
        JLabel dl = UIUtils.subLabel(desc);
        labels.add(tl, BorderLayout.NORTH);
        labels.add(dl, BorderLayout.SOUTH);
        row.add(labels, BorderLayout.WEST);
        card.add(row);
        card.add(Box.createVerticalStrut(12));
        return row;
    }

    private JPanel sectionCard(String title) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.CARD_BORDER, 1),
            new EmptyBorder(16, 16, 16, 16)));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel label = UIUtils.sectionTitle(title);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(label);
        card.add(Box.createVerticalStrut(12));
        return card;
    }

    private JPanel aligned(JPanel card) {
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        return card;
    }

    private void showChangePassword() {
        String current = JOptionPane.showInputDialog(this, "Enter current password:");
        if (current == null) return;
        String newPass = JOptionPane.showInputDialog(this, "Enter new password:");
        if (newPass == null || newPass.isBlank()) return;
        if (auth.changePassword(username, current, newPass)) {
            JOptionPane.showMessageDialog(this, "Password changed successfully.");
        } else {
            JOptionPane.showMessageDialog(this, "Current password is incorrect.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showSetSecurityQuestion() {
        String current = JOptionPane.showInputDialog(this, "Enter current password:");
        if (current == null || current.isBlank()) return;
        String q = JOptionPane.showInputDialog(this, "Enter your security question:");
        if (q == null || q.isBlank()) return;
        String a = JOptionPane.showInputDialog(this, "Enter the answer:");
        if (a == null || a.isBlank()) return;
        if (auth.setSecurityQuestion(username, current, q, a)) {
            JOptionPane.showMessageDialog(this, "Security question saved.");
        } else {
            JOptionPane.showMessageDialog(this, "Could not update the security question.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void refresh() {
        if (updateUrlField != null) updateUrlField.setText(prefs.get(KEY_UPDATE_URL, ""));
        if (autoUpdateCheck != null) autoUpdateCheck.setSelected(prefs.getBoolean(KEY_AUTO_UPDATE, false));
        if (lastCheckedValue != null) lastCheckedValue.setText(formatLastChecked(prefs.get(KEY_LAST_CHECK, "Never")));
    }

}
