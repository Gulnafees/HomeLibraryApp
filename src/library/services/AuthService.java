package library.services;

import library.models.Person;
import library.models.UserAccount;
import library.utils.FileUtil;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/**
 * Handles authentication, password management, and user accounts.
 * All data stored offline in the user-writable app folder.
 */
public class AuthService {

    private static final Path USERS_FILE = FileUtil.USERS_FILE;
    private final Map<String, UserAccount> accounts = new LinkedHashMap<>();

    public AuthService() {
        loadAccounts();
    }

    // ── Authentication ────────────────────────────────────────────────────

    /** Returns the Person if credentials match, null otherwise. */
    public Person authenticate(String username, String password) {
        if (username == null || password == null) return null;
        UserAccount account = accounts.get(username.trim().toLowerCase());
        if (account == null) return null;
        if (account.getPasswordHash().equals(hash(password))) {
            return account.toPerson();
        }
        return null;
    }

    // ── Password Recovery ─────────────────────────────────────────────────

    /** Returns the security question for a given username, or null if not set. */
    public String getSecurityQuestion(String username) {
        UserAccount acc = accounts.get(username.trim().toLowerCase());
        if (acc == null) return null;
        return acc.getSecurityQuestion();
    }

    /**
     * Resets password if the user answers their security question correctly.
     * @return true on success
     */
    public boolean resetWithSecurityAnswer(String username, String answer, String newPassword) {
        UserAccount acc = accounts.get(username.trim().toLowerCase());
        if (acc == null || acc.getSecurityQuestion() == null) return false;
        if (!acc.getSecurityAnswerHash().equals(hash(answer.trim().toLowerCase()))) return false;
        acc.setPasswordHash(hash(newPassword));
        saveAccounts();
        return true;
    }

    /**
     * Admin can reset any user's password after verifying admin credentials.
     * @return true on success
     */
    public boolean adminReset(String adminUsername, String adminPassword,
                              String targetUsername, String newPassword) {
        Person admin = authenticate(adminUsername, adminPassword);
        UserAccount adminAcc = accounts.get(adminUsername.trim().toLowerCase());
        if (admin == null || adminAcc == null || !adminAcc.isAdmin()) return false;

        UserAccount target = accounts.get(targetUsername.trim().toLowerCase());
        if (target == null) return false;

        target.setPasswordHash(hash(newPassword));
        saveAccounts();
        return true;
    }

    // ── Security Question Setup ────────────────────────────────────────────

    /**
     * Sets a security question and answer for the logged-in user.
     * Requires current password to authenticate before changing.
     */
    public boolean setSecurityQuestion(String username, String currentPassword,
                                       String question, String answer) {
        if (authenticate(username, currentPassword) == null) return false;
        UserAccount acc = accounts.get(username.trim().toLowerCase());
        if (acc == null) return false;
        acc.setSecurityQuestion(question.trim());
        acc.setSecurityAnswerHash(hash(answer.trim().toLowerCase()));
        saveAccounts();
        return true;
    }

    /**
     * Changes password for a user after verifying current password.
     */
    public boolean changePassword(String username, String currentPassword, String newPassword) {
        if (authenticate(username, currentPassword) == null) return false;
        UserAccount acc = accounts.get(username.trim().toLowerCase());
        if (acc == null) return false;
        acc.setPasswordHash(hash(newPassword));
        saveAccounts();
        return true;
    }

    // ── Account Management ────────────────────────────────────────────────────

    /**
     * Creates a new user. Returns false if username already exists.
     */
    public boolean createUser(String username, String password,
                              String role, String displayName) {
        if (username == null || username.isBlank()) return false;
        String key = username.trim().toLowerCase();
        if (accounts.containsKey(key)) return false;
        accounts.put(key, new UserAccount(key, hash(password), role, displayName));
        saveAccounts();
        return true;
    }

    /**
     * Deletes a user. Cannot delete yourself or the last Admin.
     */
    public boolean deleteUser(String username, String requestedBy) {
        String key = username == null ? "" : username.trim().toLowerCase();
        UserAccount target = accounts.get(key);
        if (target == null) return false;
        if (key.equals(requestedBy == null ? "" : requestedBy.trim().toLowerCase())) return false;
        if (target.isAdmin() && countAdmins() <= 1) return false;
        accounts.remove(key);
        saveAccounts();
        return true;
    }

    /**
     * Admin force-resets any user's password without needing the current one.
     */
    public void adminForceReset(String username, String newPassword) {
        UserAccount acc = accounts.get(username == null ? "" : username.trim().toLowerCase());
        if (acc != null) {
            acc.setPasswordHash(hash(newPassword));
            saveAccounts();
        }
    }

    /** Returns all user accounts as a list. */
    public List<UserAccount> getAllAccounts() {
        return new ArrayList<>(accounts.values());
    }

    private long countAdmins() {
        return accounts.values().stream().filter(UserAccount::isAdmin).count();
    }

    // ── Account Lookup ─────────────────────────────────────────────────────

    public List<String> getUsernames() {
        return new ArrayList<>(accounts.keySet());
    }

    public UserAccount findAccount(String username) {
        return accounts.get(username == null ? "" : username.trim().toLowerCase());
    }

    // ── Persistence ────────────────────────────────────────────────────────

    private void loadAccounts() {
        accounts.clear();
        // Add hard-coded defaults
        addDefault("nafees",  "admin123",   "Admin",        "Muhammad Nafees Ullah");
        addDefault("family",  "family123",  "FamilyMember", "Family Member");
        addDefault("guest",   "guest123",   "Guest",        "Guest Visitor");

        // Override from file if it exists
        if (Files.exists(USERS_FILE)) {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(USERS_FILE.toFile()),
                            StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.isBlank() || line.startsWith("#")) continue;
                    String[] parts = line.split("\\|", -1);
                    if (parts.length < 4) continue;
                    String user  = parts[0].trim().toLowerCase();
                    String phash = parts[1].trim();
                    String role  = parts[2].trim();
                    String disp  = parts[3].trim();
                    UserAccount acc = new UserAccount(user, phash, role, disp);
                    if (parts.length >= 6 && !parts[4].isBlank()) {
                        acc.setSecurityQuestion(parts[4].trim());
                        acc.setSecurityAnswerHash(parts[5].trim());
                    }
                    accounts.put(user, acc);
                }
            } catch (IOException ignored) {}
        }
    }

    private void addDefault(String user, String pass, String role, String display) {
        accounts.put(user, new UserAccount(user, hash(pass), role, display));
    }

    private void saveAccounts() {
        try {
            Files.createDirectories(USERS_FILE.getParent());
            List<String> lines = new ArrayList<>();
            lines.add("# HomeLibrary users file - do not edit manually");
            for (UserAccount acc : accounts.values()) {
                String sq = acc.getSecurityQuestion() == null ? "" : acc.getSecurityQuestion();
                String sa = acc.getSecurityAnswerHash() == null ? "" : acc.getSecurityAnswerHash();
                lines.add(acc.getUsername() + "|" + acc.getPasswordHash() + "|"
                        + acc.getRole() + "|" + acc.getDisplayName() + "|" + sq + "|" + sa);
            }
            Files.write(USERS_FILE, lines, StandardCharsets.UTF_8);
        } catch (IOException ignored) {}
    }

    // ── Hashing ────────────────────────────────────────────────────────────

    /** Simple SHA-256 hash for password storage. */
    public static String hash(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            // Fallback: return raw string (should never happen)
            return input;
        }
    }
}
