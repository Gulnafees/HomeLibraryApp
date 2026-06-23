package library.services;

import library.models.BookRequest;
import library.models.BookRequest.Status;
import library.models.BookRequest.Type;
import library.utils.FileUtil;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Manages book borrow/PDF-access requests.
 * Persisted in the user-writable app folder.
 *
 * Format: id | bookId | bookTitle | username | name | date | type | status | adminNote
 */
public class RequestService {

    private static final Path FILE = FileUtil.REQUESTS_FILE;
    private final List<BookRequest> requests = new ArrayList<>();
    private int nextId = 1;

    public RequestService() { load(); }

    // ── Submit ────────────────────────────────────────────────────────────────

    public BookRequest submit(String bookId, String bookTitle,
                              String username, String displayName, Type type) {
        String id = "REQ_" + (nextId++);
        BookRequest req = new BookRequest(id, bookId, bookTitle,
                username, displayName, LocalDate.now(), type);
        requests.add(req);
        save();
        return req;
    }

    // ── Admin actions ─────────────────────────────────────────────────────────

    public void approve(String requestId, String note) {
        find(requestId).ifPresent(r -> {
            r.setStatus(Status.APPROVED);
            r.setAdminNote(note);
            save();
        });
    }

    public void decline(String requestId, String note) {
        find(requestId).ifPresent(r -> {
            r.setStatus(Status.DECLINED);
            r.setAdminNote(note);
            save();
        });
    }

    // ── Queries ───────────────────────────────────────────────────────────────

    public List<BookRequest> getAll()     { return new ArrayList<>(requests); }

    public List<BookRequest> getPending() {
        return requests.stream().filter(BookRequest::isPending).collect(Collectors.toList());
    }

    public List<BookRequest> getByUser(String username) {
        return requests.stream()
            .filter(r -> r.getRequesterUsername().equalsIgnoreCase(username))
            .collect(Collectors.toList());
    }

    public int pendingCount() { return (int) requests.stream().filter(BookRequest::isPending).count(); }

    private Optional<BookRequest> find(String id) {
        return requests.stream().filter(r -> r.getId().equals(id)).findFirst();
    }

    // ── Persistence ───────────────────────────────────────────────────────────

    private void load() {
        requests.clear();
        nextId = 1;
        if (!Files.exists(FILE)) return;
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(FILE.toFile()), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] p = line.split("\t", -1);
                if (p.length < 9) continue;
                try {
                    BookRequest req = new BookRequest(
                        col(p,0), col(p,1), col(p,2), col(p,3), col(p,4),
                        LocalDate.parse(col(p,5)),
                        Type.valueOf(col(p,6))
                    );
                    req.setStatus(Status.valueOf(col(p,7)));
                    req.setAdminNote(col(p,8));
                    requests.add(req);

                    // Track max ID number
                    String digits = col(p,0).replaceAll("\\D","");
                    if (!digits.isEmpty()) nextId = Math.max(nextId, Integer.parseInt(digits) + 1);
                } catch (Exception ignored) {}
            }
        } catch (IOException ignored) {}
    }

    private void save() {
        try {
            Files.createDirectories(FILE.getParent());
            List<String> lines = new ArrayList<>();
            lines.add("# HomeLibrary requests — do not edit manually");
            for (BookRequest r : requests) {
                lines.add(String.join("\t",
                    r.getId(), r.getBookId(), r.getBookTitle(),
                    r.getRequesterUsername(), r.getRequesterName(),
                    r.getRequestDate().toString(),
                    r.getType().name(), r.getStatus().name(),
                    r.getAdminNote()
                ));
            }
            Files.write(FILE, lines, StandardCharsets.UTF_8);
        } catch (IOException ignored) {}
    }

    private String col(String[] arr, int i) {
        return (i < arr.length && arr[i] != null) ? arr[i].trim() : "";
    }
}
