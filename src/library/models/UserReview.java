package library.models;

import java.time.LocalDate;

/**
 * A user-submitted review/comment saved locally in data/reviews.txt.
 */
public class UserReview {

    private final String id;
    private final String username;
    private final String displayName;
    private final LocalDate submittedOn;
    private final int rating; // 1..5
    private final String title;
    private final String comment;

    public UserReview(String id, String username, String displayName,
                      LocalDate submittedOn, int rating, String title, String comment) {
        this.id = id;
        this.username = username;
        this.displayName = displayName;
        this.submittedOn = submittedOn;
        this.rating = Math.max(1, Math.min(5, rating));
        this.title = title == null ? "" : title;
        this.comment = comment == null ? "" : comment;
    }

    public String getId() { return id; }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public LocalDate getSubmittedOn() { return submittedOn; }
    public int getRating() { return rating; }
    public String getTitle() { return title; }
    public String getComment() { return comment; }

    public boolean isBy(String user) {
        return username != null && user != null && username.equalsIgnoreCase(user);
    }

    public String getRatingStars() {
        StringBuilder sb = new StringBuilder(5);
        for (int i = 0; i < 5; i++) sb.append(i < rating ? '★' : '☆');
        return sb.toString();
    }

    public String getSummary() {
        if (title != null && !title.isBlank()) return title.trim();
        String c = comment == null ? "" : comment.trim();
        return c.length() <= 42 ? c : c.substring(0, 42) + "…";
    }
}
