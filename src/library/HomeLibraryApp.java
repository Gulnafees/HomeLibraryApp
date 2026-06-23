package library;

import library.dialogs.LoginDialog;
import library.models.Person;
import library.panels.SettingsPanel;
import library.services.AuthService;
import library.services.LibraryManager;
import library.services.RequestService;
import library.services.ReviewService;
import library.ui.MainFrame;
import library.utils.FileUtil;
import library.utils.Theme;

import javax.swing.*;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.prefs.Preferences;

/**
 * Application entry point.
 * Run: java -cp out library.HomeLibraryApp
 */
public class HomeLibraryApp {

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch (Exception ignored) {}

        Preferences prefs = Preferences.userNodeForPackage(SettingsPanel.class);
        Theme.apply(prefs.getBoolean("darkMode", false));
        FileUtil.ensureDirectories();

        if (!Files.exists(FileUtil.BOOKS_FILE)) createSampleData();

        SwingUtilities.invokeLater(HomeLibraryApp::boot);
    }

    private static void boot() {
        LibraryManager manager  = new LibraryManager();
        AuthService    auth     = new AuthService();
        RequestService requests  = new RequestService();
        ReviewService  reviews   = new ReviewService();

        try {
            if (Files.exists(FileUtil.BOOKS_FILE))
                manager.loadFromFile(FileUtil.BOOKS_FILE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                "Could not load books.txt:\n" + e.getMessage()
                + "\n\nStarting with an empty library.",
                "Load Warning", JOptionPane.WARNING_MESSAGE);
        }

        LoginDialog login = new LoginDialog(null, auth);
        login.setVisible(true);
        if (!login.isLoggedIn()) System.exit(0);

        Person user     = login.getUser();
        String username = login.getUsername();

        MainFrame frame = new MainFrame(manager, auth, requests, reviews, user, username);
        showUpdateSetupHintIfNeeded(frame);
    }

    private static void showUpdateSetupHintIfNeeded(MainFrame frame) {
        try {
            Preferences prefs = Preferences.userNodeForPackage(SettingsPanel.class);
            if (prefs.getBoolean("updateHintShown", false)) return;
            if (prefs.get("updateServerUrl", "").trim().isEmpty()) {
                JOptionPane.showMessageDialog(frame,
                    "No update server is configured yet.\n\nOpen Settings → Updates and paste your GitHub Releases API URL\nor your own JSON update manifest URL to enable one-click updates.",
                    "Updates", JOptionPane.INFORMATION_MESSAGE);
                prefs.putBoolean("updateHintShown", true);
            }
        } catch (Exception ignored) {}
    }

    private static void createSampleData() {
        String[] lines = {
            "Book_id\tTitle\tAuthor\tLanguage\tGenre\tVolumes\tCopies\tPrice (Rs)\tCupboard #\tShelf Name\tBuyer/Owner\tRating\tReading Status\tBorrowed By\tBorrow Date\tOwnership\tCoverPath\tPdfPath\tPdfDriveUrl",
            "B_1\tSahih Al-Bukhari\tImam Bukhari\tArabic\tHadith\t9\t1\t3500\tA\tIslamic\tNafees Ullah\t5\tCompleted\t\t\tPURCHASED\t\t\t",
            "B_2\tRiyad us Saliheen\tImam Nawawi\tArabic\tIslamic\t1\t2\t800\tA\tIslamic\tNafees Ullah\t5\tCompleted\t\t\tPURCHASED\t\t\t",
            "B_3\tPakistan: A Hard Country\tAnatol Lieven\tEnglish\tPolitics\t1\t1\t1200\tB\tEnglish\tNafees Ullah\t4\tCompleted\t\t\tPURCHASED\t\t\t",
            "B_4\tThe Alchemist\tPaulo Coelho\tEnglish\tFiction\t1\t1\t600\tB\tEnglish\tFarhan\t4\tReading\t\t\tGIFT\t\t\t",
            "B_5\tAtomic Habits\tJames Clear\tEnglish\tSelf-Help\t1\t1\t1100\tB\tEnglish\tNafees Ullah\t5\tCompleted\t\t\tPURCHASED\t\t\t",
        };
        try {
            Files.createDirectories(FileUtil.DATA_DIR);
            Files.write(FileUtil.BOOKS_FILE,
                Arrays.asList(lines), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
    }
}
