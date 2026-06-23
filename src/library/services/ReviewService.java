package library.services;

import library.models.UserReview;
import library.utils.FileUtil;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Stores and loads local user reviews/comments.
 * File format: id | username | displayName | date | rating | title | comment
 */
public class ReviewService {

    private static final Path FILE = FileUtil.REVIEWS_FILE;

    private final List<UserReview> reviews = new ArrayList<>();
    private int nextId = 1;

    public ReviewService() {
        load();
    }

    public synchronized UserReview submit(String username, String displayName,
                                          int rating, String title, String comment) {
        String id = "REV_" + nextId++;
        UserReview review = new UserReview(
            id,
            normalize(username),
            normalize(displayName),
            LocalDate.now(),
            Math.max(1, Math.min(5, rating)),
            normalize(title),
            normalize(comment)
        );
        reviews.add(review);
        save();
        return review;
    }

    public synchronized boolean delete(String id) {
        boolean removed = reviews.removeIf(r -> r.getId().equalsIgnoreCase(id));
        if (removed) save();
        return removed;
    }

    public synchronized List<UserReview> getAll() {
        return new ArrayList<>(reviews);
    }

    public synchronized List<UserReview> getByUser(String username) {
        return reviews.stream()
            .filter(r -> r.isBy(username))
            .collect(Collectors.toList());
    }

    public synchronized double getAverageRating(List<UserReview> list) {
        if (list == null || list.isEmpty()) return 0.0;
        return list.stream().mapToInt(UserReview::getRating).average().orElse(0.0);
    }

    public synchronized int count() {
        return reviews.size();
    }

    private void load() {
        reviews.clear();
        nextId = 1;
        if (!Files.exists(FILE)) return;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(FILE.toFile()), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] p = line.split("\t", -1);
                if (p.length < 7) continue;
                try {
                    UserReview review = new UserReview(
                        col(p, 0),
                        col(p, 1),
                        col(p, 2),
                        LocalDate.parse(col(p, 3)),
                        Integer.parseInt(col(p, 4)),
                        decode(col(p, 5)),
                        decode(col(p, 6))
                    );
                    reviews.add(review);

                    String digits = review.getId().replaceAll("\\D", "");
                    if (!digits.isEmpty()) {
                        nextId = Math.max(nextId, Integer.parseInt(digits) + 1);
                    }
                } catch (Exception ignored) {
                }
            }
        } catch (IOException ignored) {
        }
    }

    private void save() {
        try {
            Files.createDirectories(FILE.getParent());
            List<String> lines = new ArrayList<>();
            lines.add("# HomeLibrary reviews — do not edit manually");
            for (UserReview r : reviews) {
                lines.add(String.join("\t",
                    r.getId(),
                    encode(r.getUsername()),
                    encode(r.getDisplayName()),
                    r.getSubmittedOn().toString(),
                    String.valueOf(r.getRating()),
                    encode(r.getTitle()),
                    encode(r.getComment())
                ));
            }
            Files.write(FILE, lines, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    private String col(String[] arr, int i) {
        return (i < arr.length && arr[i] != null) ? arr[i].trim() : "";
    }

    private String normalize(String v) {
        return v == null ? "" : v.trim();
    }

    private String encode(String value) {
        if (value == null) return "";
        return value
            .replace("\\", "\\\\")
            .replace("\t", "\\t")
            .replace("\r", "")
            .replace("\n", "\\n");
    }

    private String decode(String value) {
        if (value == null || value.isEmpty()) return "";
        StringBuilder out = new StringBuilder(value.length());
        boolean esc = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (esc) {
                switch (c) {
                    case 't' -> out.append('\t');
                    case 'n' -> out.append('\n');
                    case 'r' -> out.append('\r');
                    case '\\' -> out.append('\\');
                    default -> out.append(c);
                }
                esc = false;
            } else if (c == '\\') {
                esc = true;
            } else {
                out.append(c);
            }
        }
        if (esc) out.append('\\');
        return out.toString();
    }
}
