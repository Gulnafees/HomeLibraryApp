package library.utils;

import javax.swing.*;
import java.awt.*;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Central theme manager.
 * Call Theme.apply(dark) to switch modes; registered listeners are notified.
 */
public final class Theme {

    private Theme() {}

    // ── Mode ──────────────────────────────────────────────────────────────────
    public static boolean isDark = false;

    // ── Fixed Colors (same in both modes) ────────────────────────────────────
    public static final Color SIDEBAR_BG        = new Color(0x1a2744);
    public static final Color SIDEBAR_HOVER     = new Color(0x243358);
    public static final Color SIDEBAR_TEXT      = new Color(0x94a3b8);
    public static final Color SIDEBAR_TEXT_ACT  = new Color(0xf1f5f9);

    public static final Color ACCENT            = new Color(0x3b82f6);
    public static final Color ACCENT_HOVER      = new Color(0x2563eb);
    public static final Color ACCENT_LIGHT      = new Color(0xdbeafe);

    public static final Color SUCCESS           = new Color(0x22c55e);
    public static final Color SUCCESS_LIGHT     = new Color(0xdcfce7);
    public static final Color WARNING           = new Color(0xf59e0b);
    public static final Color WARNING_LIGHT     = new Color(0xfef3c7);
    public static final Color DANGER            = new Color(0xef4444);
    public static final Color DANGER_LIGHT      = new Color(0xfee2e2);
    public static final Color PURPLE            = new Color(0x8b5cf6);
    public static final Color PURPLE_LIGHT      = new Color(0xede9fe);

    // ── Dynamic Colors (change with mode) ────────────────────────────────────
    public static Color CONTENT_BG;
    public static Color CARD_BG;
    public static Color CARD_BORDER;
    public static Color TEXT_PRIMARY;
    public static Color TEXT_SECONDARY;
    public static Color TEXT_MUTED;
    public static Color TABLE_HEADER_BG;
    public static Color TABLE_ROW_ALT;
    public static Color TABLE_BORDER;
    public static Color INPUT_BG;
    public static Color INPUT_BORDER;
    public static Color HEADER_BG;
    public static Color SEPARATOR;

    private static final Path URDU_FONT_FILE = Paths.get("assets", "fonts", "JameelNooriNastaleeq.ttf");
    private static final String[] PREFERRED_UI_FAMILIES = {
        "Jameel Noori Nastaleeq",
        "Noto Nastaliq Urdu",
        "Segoe UI",
        "SansSerif"
    };
    private static final String[] PREFERRED_MONO_FAMILIES = {
        "Consolas",
        "Cascadia Mono",
        "Monospaced"
    };
    private static final String UI_FONT_FAMILY = resolveFontFamily(PREFERRED_UI_FAMILIES, URDU_FONT_FILE);
    private static final String MONO_FONT_FAMILY = resolveFontFamily(PREFERRED_MONO_FAMILIES, null);

    private static String resolveFontFamily(String[] preferred, Path bundledFont) {
        if (bundledFont != null && Files.exists(bundledFont)) {
            try (InputStream in = Files.newInputStream(bundledFont)) {
                Font base = Font.createFont(Font.TRUETYPE_FONT, in);
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(base);
                return base.getFamily();
            } catch (Exception ignored) {
                // Fall through to installed fonts.
            }
        }

        Set<String> available = Set.of(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String family : preferred) {
            if (available.contains(family)) return family;
        }
        return "SansSerif";
    }

    private static Font uiFont(int style, float size) {
        return new Font(UI_FONT_FAMILY, style, Math.round(size));
    }

    private static Font monoFont(int style, float size) {
        return new Font(MONO_FONT_FAMILY, style, Math.round(size));
    }

    // ── Fonts ─────────────────────────────────────────────────────────────────
    public static final Font FONT_TITLE   = uiFont(Font.BOLD, 22f);
    public static final Font FONT_HEADING = uiFont(Font.BOLD, 16f);
    public static final Font FONT_SUBHEAD = uiFont(Font.BOLD, 13f);
    public static final Font FONT_BODY    = uiFont(Font.PLAIN, 13f);
    public static final Font FONT_SMALL   = uiFont(Font.PLAIN, 11f);
    public static final Font FONT_MONO    = monoFont(Font.PLAIN, 13f);
    public static final Font FONT_NAV     = uiFont(Font.PLAIN, 13f);
    public static final Font FONT_NAV_ACT = uiFont(Font.BOLD, 13f);
    public static final Font FONT_STAT    = uiFont(Font.BOLD, 32f);

    // ── Change Listeners ──────────────────────────────────────────────────────
    private static final List<Runnable> listeners = new ArrayList<>();

    public static void addChangeListener(Runnable r) { listeners.add(r); }
    public static void removeChangeListener(Runnable r) { listeners.remove(r); }

    // ── Apply ─────────────────────────────────────────────────────────────────

    public static void apply(boolean dark) {
        isDark = dark;
        if (dark) {
            CONTENT_BG       = new Color(0x0f172a);
            CARD_BG          = new Color(0x1e293b);
            CARD_BORDER      = new Color(0x334155);
            TEXT_PRIMARY     = new Color(0xf1f5f9);
            TEXT_SECONDARY   = new Color(0x94a3b8);
            TEXT_MUTED       = new Color(0x64748b);
            TABLE_HEADER_BG  = new Color(0x243358);
            TABLE_ROW_ALT    = new Color(0x162032);
            TABLE_BORDER     = new Color(0x334155);
            INPUT_BG         = new Color(0x1e293b);
            INPUT_BORDER     = new Color(0x475569);
            HEADER_BG        = new Color(0x1e2a4a);
            SEPARATOR        = new Color(0x334155);
        } else {
            CONTENT_BG       = new Color(0xf0f4f8);
            CARD_BG          = Color.WHITE;
            CARD_BORDER      = new Color(0xe2e8f0);
            TEXT_PRIMARY     = new Color(0x1e293b);
            TEXT_SECONDARY   = new Color(0x64748b);
            TEXT_MUTED       = new Color(0x94a3b8);
            TABLE_HEADER_BG  = new Color(0xf8fafc);
            TABLE_ROW_ALT    = new Color(0xf8fafc);
            TABLE_BORDER     = new Color(0xe2e8f0);
            INPUT_BG         = Color.WHITE;
            INPUT_BORDER     = new Color(0xcbd5e1);
            HEADER_BG        = Color.WHITE;
            SEPARATOR        = new Color(0xe2e8f0);
        }
        applyToUIManager();
        listeners.forEach(Runnable::run);
    }

    /** Pre-initialise with light mode. */
    static { apply(false); }

    /** Sets global Swing defaults to match current theme. */
    public static void applyToUIManager() {
        Font base = FONT_BODY;
        UIManager.put("Label.font",             base);
        UIManager.put("Button.font",            base);
        UIManager.put("TextField.font",         base);
        UIManager.put("TextArea.font",          base);
        UIManager.put("ComboBox.font",          base);
        UIManager.put("Table.font",             base);
        UIManager.put("TableHeader.font",       FONT_SUBHEAD);
        UIManager.put("OptionPane.messageFont", base);
        UIManager.put("OptionPane.buttonFont",  base);
        UIManager.put("EditorPane.font",        base);
        UIManager.put("ToolTip.font",           FONT_SMALL);

        UIManager.put("Panel.background",          CONTENT_BG);
        UIManager.put("OptionPane.background",     CARD_BG);
        UIManager.put("OptionPane.messageForeground", TEXT_PRIMARY);
        UIManager.put("TextField.background",      INPUT_BG);
        UIManager.put("TextField.foreground",      TEXT_PRIMARY);
        UIManager.put("TextField.caretForeground", ACCENT);
        UIManager.put("TextField.selectionBackground", ACCENT_LIGHT);
        UIManager.put("ComboBox.background",       INPUT_BG);
        UIManager.put("ComboBox.foreground",       TEXT_PRIMARY);
        UIManager.put("Table.background",          CARD_BG);
        UIManager.put("Table.foreground",          TEXT_PRIMARY);
        UIManager.put("Table.selectionBackground", ACCENT_LIGHT);
        UIManager.put("Table.selectionForeground", ACCENT);
        UIManager.put("Table.gridColor",           TABLE_BORDER);
        UIManager.put("TableHeader.background",    TABLE_HEADER_BG);
        UIManager.put("TableHeader.foreground",    TEXT_SECONDARY);
        UIManager.put("ScrollPane.background",     CARD_BG);
        UIManager.put("Viewport.background",       CARD_BG);
    }

    /** Convenience: alpha blend a color. */
    public static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }

    /** Convenience: lighter version of a color. */
    public static Color lighter(Color c, float factor) {
        int r = Math.min(255, (int)(c.getRed()   + (255 - c.getRed())   * factor));
        int g = Math.min(255, (int)(c.getGreen() + (255 - c.getGreen()) * factor));
        int b = Math.min(255, (int)(c.getBlue()  + (255 - c.getBlue())  * factor));
        return new Color(r, g, b);
    }
}
