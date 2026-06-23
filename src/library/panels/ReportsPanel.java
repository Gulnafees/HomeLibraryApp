package library.panels;

import library.models.Person;
import library.services.LibraryManager;
import library.utils.Theme;
import library.utils.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Reports panel — renders a rich HTML summary report.
 * Supports regenerating, exporting to HTML file, and printing.
 */
public class ReportsPanel extends JPanel {

    private final LibraryManager manager;
    private final Person user;

    private JEditorPane reportPane;
    private JLabel statusLabel;

    public ReportsPanel(LibraryManager manager, Person user) {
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

        root.add(UIUtils.pageHeader("Reports", "Generate and export detailed library reports"), BorderLayout.NORTH);
        root.add(buildContent(), BorderLayout.CENTER);

        add(root, BorderLayout.CENTER);
    }

    private JPanel buildContent() {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);

        // ── Toolbar ──
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);

        JButton genBtn = UIUtils.primaryButton("Generate Report");
        genBtn.addActionListener(e -> generateReport());

        JButton exportBtn = UIUtils.secondaryButton("Export HTML");
        exportBtn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.INPUT_BORDER), new EmptyBorder(7, 14, 7, 14)));
        exportBtn.addActionListener(e -> exportReport());

        JButton printBtn = UIUtils.secondaryButton("Print");
        printBtn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.INPUT_BORDER), new EmptyBorder(7, 14, 7, 14)));
        printBtn.addActionListener(e -> printReport());

        statusLabel = UIUtils.subLabel("Click 'Generate Report' to build the report.");

        left.add(genBtn);
        left.add(exportBtn);
        left.add(printBtn);
        left.add(Box.createHorizontalStrut(12));
        left.add(statusLabel);

        toolbar.add(left, BorderLayout.WEST);
        p.add(toolbar, BorderLayout.NORTH);

        // ── Report Viewer ──
        UIUtils.RoundedCard card = new UIUtils.RoundedCard(12);
        card.setLayout(new BorderLayout());

        reportPane = new JEditorPane("text/html", buildPlaceholderHtml());
        reportPane.setEditable(false);
        reportPane.setBackground(Color.WHITE);
        reportPane.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        reportPane.setFont(Theme.FONT_BODY);

        JScrollPane scroll = new JScrollPane(reportPane);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(14);

        card.add(scroll, BorderLayout.CENTER);
        p.add(card, BorderLayout.CENTER);
        return p;
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    private void generateReport() {
        statusLabel.setText("Generating…");
        statusLabel.setForeground(Theme.TEXT_MUTED);
        SwingUtilities.invokeLater(() -> {
            try {
                String html = manager.buildReportHtml(user);
                reportPane.setText(html);
                reportPane.setCaretPosition(0);
                statusLabel.setText("Report generated at " +
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
                statusLabel.setForeground(Theme.SUCCESS);
            } catch (Exception ex) {
                statusLabel.setText("Error: " + ex.getMessage());
                statusLabel.setForeground(Theme.DANGER);
            }
        });
    }

    private void exportReport() {
        String html = reportPane.getText();
        if (html.contains("Click 'Generate Report'")) {
            JOptionPane.showMessageDialog(this,
                "Please generate the report first.", "No Report", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String filename = "report_" + ts + ".html";
            Files.write(Paths.get(filename), html.getBytes(StandardCharsets.UTF_8));
            statusLabel.setText("Exported: " + filename);
            statusLabel.setForeground(Theme.SUCCESS);
            JOptionPane.showMessageDialog(this,
                "Report exported to: " + filename, "Export Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                "Export failed:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void printReport() {
        try {
            reportPane.print();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Print failed:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ── Refresh ───────────────────────────────────────────────────────────────

    public void refresh() {
        // Regenerate automatically if report is already showing
        String current = reportPane.getText();
        if (current != null && !current.contains("Click 'Generate Report'")) {
            generateReport();
        }
    }

    // ── Placeholder ───────────────────────────────────────────────────────────

    private String buildPlaceholderHtml() {
        return "<html><body style='font-family:Segoe UI,Arial;background:#f8faff;"
             + "color:#1e293b;padding:40px;text-align:center;'>"
             + "<div style='margin-top:80px;'>"
             + "<div style='font-size:48px;color:#e2e8f0;'>📊</div>"
             + "<h2 style='color:#64748b;font-weight:400;margin-top:16px;'>Report not generated yet</h2>"
             + "<p style='color:#94a3b8;'>Click <b>Generate Report</b> in the toolbar to produce<br>"
             + "a detailed summary of your home library.</p>"
             + "</div></body></html>";
    }
}
