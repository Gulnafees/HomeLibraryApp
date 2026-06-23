package library.utils;

import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.zip.*;

/** File I/O utilities for backup, restore, and data management. */
public final class FileUtil {

    private FileUtil() {}

    /**
     * User-writable application root.
     * Keeps data out of Program Files so saves work after installation.
     */
    public static final Path APP_DIR   = Paths.get(System.getProperty("user.home"), ".homelibrary");
    public static final Path DATA_DIR  = APP_DIR.resolve("data");
    public static final Path BOOKS_FILE = DATA_DIR.resolve("books.txt");
    public static final Path USERS_FILE = DATA_DIR.resolve("users.dat");
    public static final Path REQUESTS_FILE = DATA_DIR.resolve("requests.txt");
    public static final Path REVIEWS_FILE = DATA_DIR.resolve("reviews.txt");
    public static final Path BACKUP_DIR = APP_DIR.resolve("backup");
    public static final Path ASSETS_DIR = APP_DIR.resolve("assets");
    public static final Path COVERS_DIR = ASSETS_DIR.resolve("covers");
    public static final Path PDFS_DIR   = ASSETS_DIR.resolve("pdfs");

    private static final Path LEGACY_DATA_DIR = Paths.get("data");
    private static final Path LEGACY_BACKUP_DIR = Paths.get("backup");
    private static final Path LEGACY_COVERS_DIR = Paths.get("assets", "covers");
    private static final Path LEGACY_PDFS_DIR   = Paths.get("assets", "pdfs");
    private static final Path LEGACY_USERS_FILE  = LEGACY_DATA_DIR.resolve("users.dat");
    private static final Path LEGACY_REQUESTS_FILE = LEGACY_DATA_DIR.resolve("requests.txt");
    private static final Path LEGACY_REVIEWS_FILE  = LEGACY_DATA_DIR.resolve("reviews.txt");
    private static final Path LEGACY_BOOKS_FILE    = LEGACY_DATA_DIR.resolve("books.txt");

    /** Creates all required application directories and migrates legacy files. */
    public static void ensureDirectories() {
        for (Path dir : new Path[]{APP_DIR, DATA_DIR, BACKUP_DIR, ASSETS_DIR, COVERS_DIR, PDFS_DIR}) {
            try { Files.createDirectories(dir); }
            catch (IOException ignored) {}
        }

        // Keep project-local asset folders available for bundled resources.
        for (Path dir : new Path[]{Paths.get("assets", "icons"), Paths.get("assets", "fonts")}) {
            try { Files.createDirectories(dir); }
            catch (IOException ignored) {}
        }

        migrateLegacyDataIfNeeded();
    }

    /** Copies old install-folder data into the new user-writable app folder. */
    public static void migrateLegacyDataIfNeeded() {
        try {
            copyFileIfMissing(LEGACY_BOOKS_FILE, BOOKS_FILE);
            copyFileIfMissing(LEGACY_USERS_FILE, USERS_FILE);
            copyFileIfMissing(LEGACY_REQUESTS_FILE, REQUESTS_FILE);
            copyFileIfMissing(LEGACY_REVIEWS_FILE, REVIEWS_FILE);
            copyTreeIfMissing(LEGACY_COVERS_DIR, COVERS_DIR);
            copyTreeIfMissing(LEGACY_PDFS_DIR, PDFS_DIR);
            copyTreeIfMissing(LEGACY_BACKUP_DIR, BACKUP_DIR);
        } catch (Exception ignored) {}
    }

    /**
     * Creates a timestamped ZIP backup of the app data and local assets.
     * @return path to the created ZIP file
     */
    public static Path createBackup() throws IOException {
        ensureDirectories();
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path zipPath = BACKUP_DIR.resolve("backup_" + ts + ".zip");

        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipPath.toFile()))) {
            addFolderToZip(zos, DATA_DIR, "data");
            addFolderToZip(zos, COVERS_DIR, "assets/covers");
            addFolderToZip(zos, PDFS_DIR, "assets/pdfs");
        }
        return zipPath;
    }

    /**
     * Restores data from a ZIP backup file.
     * Existing app-folder contents are overwritten where present.
     */
    public static void restoreBackup(Path zipPath) throws IOException {
        ensureDirectories();
        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipPath.toFile()))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                Path target = APP_DIR.resolve(entry.getName()).normalize();
                if (!target.startsWith(APP_DIR)) continue; // ZIP slip guard
                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(zis, target, StandardCopyOption.REPLACE_EXISTING);
                }
                zis.closeEntry();
            }
        }
    }

    /** Copies an image file into the user-writable covers directory. */
    public static String saveCoverImage(File sourceFile) throws IOException {
        ensureDirectories();
        String ext = getExtension(sourceFile.getName());
        String name = System.currentTimeMillis() + ext;
        Path dest = COVERS_DIR.resolve(name);
        Files.copy(sourceFile.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);
        return dest.toString();
    }

    /** Copies a PDF into the user-writable pdfs directory. */
    public static String savePdf(File sourceFile) throws IOException {
        ensureDirectories();
        String name = System.currentTimeMillis() + ".pdf";
        Path dest = PDFS_DIR.resolve(name);
        Files.copy(sourceFile.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);
        return dest.toString();
    }

    /** Opens a file using the OS default application. */
    public static void openFile(String path) throws IOException {
        if (path == null || path.isBlank()) throw new IOException("No path specified.");
        File f = new File(path);
        if (!f.exists()) throw new IOException("File not found: " + path);
        java.awt.Desktop.getDesktop().open(f);
    }

    /** Returns true if a path points to an existing file. */
    public static boolean exists(String path) {
        return path != null && !path.isBlank() && new File(path).exists();
    }

    /** Returns true if Desktop is supported (for opening files). */
    public static boolean desktopSupported() {
        return java.awt.Desktop.isDesktopSupported()
            && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.OPEN);
    }

    /** Returns latest backup file, or null if none. */
    public static File latestBackup() {
        try {
            if (!Files.exists(BACKUP_DIR)) return null;
            return Files.list(BACKUP_DIR)
                .filter(p -> p.toString().endsWith(".zip"))
                .map(Path::toFile)
                .max((a, b) -> Long.compare(a.lastModified(), b.lastModified()))
                .orElse(null);
        } catch (IOException e) {
            return null;
        }
    }

    private static void addFolderToZip(ZipOutputStream zos, Path root, String zipRootName) throws IOException {
        if (!Files.exists(root)) return;
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                if (!dir.equals(root)) {
                    String entryName = zipRootName + "/" + root.relativize(dir).toString().replace('\\', '/');
                    zos.putNextEntry(new ZipEntry(entryName + "/"));
                    zos.closeEntry();
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                String entryName = zipRootName + "/" + root.relativize(file).toString().replace('\\', '/');
                zos.putNextEntry(new ZipEntry(entryName));
                Files.copy(file, zos);
                zos.closeEntry();
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void copyFileIfMissing(Path source, Path target) throws IOException {
        if (Files.exists(target) || !Files.exists(source)) return;
        Files.createDirectories(target.getParent());
        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
    }

    private static void copyTreeIfMissing(Path sourceDir, Path targetDir) throws IOException {
        if (!Files.exists(sourceDir)) return;
        Files.createDirectories(targetDir);
        Files.walkFileTree(sourceDir, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Path rel = sourceDir.relativize(dir);
                Path dest = targetDir.resolve(rel);
                Files.createDirectories(dest);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Path rel = sourceDir.relativize(file);
                Path dest = targetDir.resolve(rel);
                if (!Files.exists(dest)) {
                    Files.createDirectories(dest.getParent());
                    Files.copy(file, dest, StandardCopyOption.REPLACE_EXISTING);
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static String getExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot >= 0 ? filename.substring(dot).toLowerCase() : "";
    }
}
