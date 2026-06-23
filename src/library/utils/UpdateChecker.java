package library.utils;

import java.awt.Desktop;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

/**
 * Checks a GitHub Releases API URL or a custom JSON manifest for updates.
 *
 * Supported JSON keys:
 *  - version / tag_name
 *  - name / title
 *  - notes / body / changelog / releaseNotes
 *  - releaseUrl / html_url / url
 *  - downloadUrl / browser_download_url
 */
public final class UpdateChecker {

    private UpdateChecker() {}

    public static final String CURRENT_VERSION = "2.1.3";

    private static final int TIMEOUT_MS = 8000;

    public static class UpdateInfo {
        public final boolean updateAvailable;
        public final String latestVersion;
        public final String releaseName;
        public final String releaseNotes;
        public final String releaseUrl;
        public final String downloadUrl;
        public final String error;

        UpdateInfo(boolean updateAvailable, String latestVersion,
                   String releaseName, String releaseNotes,
                   String releaseUrl, String downloadUrl) {
            this.updateAvailable = updateAvailable;
            this.latestVersion = latestVersion;
            this.releaseName = releaseName;
            this.releaseNotes = releaseNotes;
            this.releaseUrl = releaseUrl;
            this.downloadUrl = downloadUrl;
            this.error = null;
        }

        UpdateInfo(String error) {
            this.updateAvailable = false;
            this.latestVersion = null;
            this.releaseName = null;
            this.releaseNotes = null;
            this.releaseUrl = null;
            this.downloadUrl = null;
            this.error = error;
        }

        public boolean hasError() { return error != null; }
    }

    /**
     * Checks the given update URL. The URL can point to:
     *  - GitHub Releases latest API JSON
     *  - A custom manifest JSON file hosted anywhere public
     */
    public static UpdateInfo check(String updateUrl) {
        if (updateUrl == null || updateUrl.isBlank()) {
            return new UpdateInfo("No update server configured. Open Settings → Updates and paste your update URL.");
        }

        try {
            String json = fetchJson(updateUrl.trim());
            String versionRaw = firstNonBlank(
                extractField(json, "version"),
                extractField(json, "tag_name")
            );
            String releaseName = firstNonBlank(
                extractField(json, "name"),
                extractField(json, "title"),
                versionRaw
            );
            String notes = firstNonBlank(
                extractField(json, "notes"),
                extractField(json, "body"),
                extractField(json, "changelog"),
                extractField(json, "releaseNotes")
            );
            String releaseUrl = firstNonBlank(
                extractField(json, "releaseUrl"),
                extractField(json, "html_url"),
                extractField(json, "url"),
                updateUrl.trim()
            );
            String downloadUrl = firstNonBlank(
                extractField(json, "downloadUrl"),
                extractFirstAssetUrl(json),
                extractField(json, "browser_download_url")
            );

            if (versionRaw == null || versionRaw.isBlank()) {
                return new UpdateInfo("Update manifest did not include a version number.");
            }

            String remoteVersion = versionRaw.startsWith("v") ? versionRaw.substring(1) : versionRaw;
            if (downloadUrl == null || downloadUrl.isBlank()) {
                downloadUrl = releaseUrl;
            }

            boolean newer = isNewerVersion(remoteVersion, CURRENT_VERSION);
            return new UpdateInfo(newer, remoteVersion,
                releaseName == null || releaseName.isBlank() ? remoteVersion : releaseName,
                notes == null ? "" : notes,
                releaseUrl,
                downloadUrl);
        } catch (UnknownHostException e) {
            return new UpdateInfo("No internet connection. Please check your network and try again.");
        } catch (Exception e) {
            return new UpdateInfo("Could not check updates: " + e.getMessage());
        }
    }

    public static void openDownloadPage(String url) throws Exception {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(new URI(url));
        } else {
            throw new Exception("Cannot open browser automatically. Visit: " + url);
        }
    }

    public static Path downloadUpdate(UpdateInfo info) throws IOException {
        if (info == null || info.downloadUrl == null || info.downloadUrl.isBlank()) {
            throw new IOException("No download URL available.");
        }
        Path dir = Paths.get("backup", "updates");
        Files.createDirectories(dir);
        String ext = guessExtension(info.downloadUrl);
        Path target = dir.resolve("HomeLibraryApp_" + safeFilePart(info.latestVersion) + ext);
        downloadToFile(info.downloadUrl, target);
        return target;
    }

    public static void launchDownloaded(Path file) throws Exception {
        if (file == null || !Files.exists(file)) {
            throw new IOException("Update file not found.");
        }
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".jar")) {
            new ProcessBuilder(getJavaCommand(), "-jar", file.toAbsolutePath().toString())
                .inheritIO().start();
            return;
        }
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            Desktop.getDesktop().open(file.toFile());
            return;
        }
        throw new IOException("Downloaded update saved at: " + file.toAbsolutePath());
    }

    public static boolean isNewerVersion(String remote, String current) {
        int[] r = parseVersion(remote);
        int[] c = parseVersion(current);
        for (int i = 0; i < Math.max(r.length, c.length); i++) {
            int rv = i < r.length ? r[i] : 0;
            int cv = i < c.length ? c[i] : 0;
            if (rv > cv) return true;
            if (rv < cv) return false;
        }
        return false;
    }

    private static String fetchJson(String urlStr) throws IOException {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        conn.setRequestProperty("Accept", "application/json, application/vnd.github+json");
        conn.setRequestProperty("User-Agent", "HomeLibraryApp/" + CURRENT_VERSION);

        int code = conn.getResponseCode();
        if (code != 200) {
            throw new IOException("Server returned HTTP " + code);
        }

        try (InputStream is = conn.getInputStream();
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            return sb.toString();
        }
    }

    private static void downloadToFile(String urlStr, Path target) throws IOException {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        conn.setRequestProperty("User-Agent", "HomeLibraryApp/" + CURRENT_VERSION);
        int code = conn.getResponseCode();
        if (code != 200) {
            throw new IOException("Download failed with HTTP " + code);
        }
        try (InputStream in = conn.getInputStream()) {
            Files.copy(in, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String extractField(String json, String key) {
        if (json == null) return null;
        String search = "\"" + key + "\"";
        int idx = json.indexOf(search);
        if (idx < 0) return null;
        idx += search.length();
        while (idx < json.length() && (json.charAt(idx) == ' ' || json.charAt(idx) == ':')) idx++;
        if (idx >= json.length()) return null;
        if (json.startsWith("null", idx)) return null;
        if (json.charAt(idx) != '"') return null;
        idx++;
        StringBuilder sb = new StringBuilder();
        while (idx < json.length()) {
            char c = json.charAt(idx);
            if (c == '\\' && idx + 1 < json.length()) {
                char next = json.charAt(idx + 1);
                if (next == '"') { sb.append('"'); idx += 2; continue; }
                if (next == 'n') { sb.append('\n'); idx += 2; continue; }
                if (next == 'r') { idx += 2; continue; }
                if (next == '\\') { sb.append('\\'); idx += 2; continue; }
            }
            if (c == '"') break;
            sb.append(c);
            idx++;
        }
        return sb.toString();
    }

    private static String extractFirstAssetUrl(String json) {
        if (json == null) return null;
        int idx = json.indexOf("\"browser_download_url\"");
        if (idx < 0) return null;
        idx = json.indexOf(':', idx);
        if (idx < 0) return null;
        idx++;
        while (idx < json.length() && Character.isWhitespace(json.charAt(idx))) idx++;
        if (idx >= json.length() || json.charAt(idx) != '"') return null;
        idx++;
        StringBuilder sb = new StringBuilder();
        while (idx < json.length()) {
            char c = json.charAt(idx);
            if (c == '\\' && idx + 1 < json.length()) {
                char next = json.charAt(idx + 1);
                if (next == '"') { sb.append('"'); idx += 2; continue; }
                if (next == '\\') { sb.append('\\'); idx += 2; continue; }
            }
            if (c == '"') break;
            sb.append(c);
            idx++;
        }
        return sb.toString();
    }

    private static String firstNonBlank(String... values) {
        if (values == null) return null;
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }

    private static int[] parseVersion(String v) {
        if (v == null || v.isBlank()) return new int[]{0};
        String[] parts = v.strip().split("\\.");
        int[] nums = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try { nums[i] = Integer.parseInt(parts[i].replaceAll("[^0-9]", "")); }
            catch (NumberFormatException e) { nums[i] = 0; }
        }
        return nums;
    }

    private static String guessExtension(String url) {
        String path = url;
        int q = path.indexOf('?');
        if (q >= 0) path = path.substring(0, q);
        int dot = path.lastIndexOf('.');
        if (dot >= 0 && path.substring(dot).length() <= 6) return path.substring(dot);
        return ".bin";
    }

    private static String safeFilePart(String value) {
        if (value == null || value.isBlank()) return "update";
        return value.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private static String getJavaCommand() {
        String javaHome = System.getProperty("java.home");
        Path java = Paths.get(javaHome, "bin", isWindows() ? "java.exe" : "java");
        return java.toAbsolutePath().toString();
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }
}
