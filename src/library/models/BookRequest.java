package library.models;

import java.time.LocalDate;

/**
 * Represents a book request submitted by a FamilyMember or Guest.
 * Stored in data/requests.txt
 */
public class BookRequest {

    public enum Type   { BORROW, PDF_ACCESS }
    public enum Status { PENDING, APPROVED, DECLINED }

    private final String    id;
    private final String    bookId;
    private final String    bookTitle;
    private final String    requesterUsername;
    private final String    requesterName;
    private final LocalDate requestDate;
    private final Type      type;
    private       Status    status;
    private       String    adminNote;

    public BookRequest(String id, String bookId, String bookTitle,
                       String requesterUsername, String requesterName,
                       LocalDate requestDate, Type type) {
        this.id                = id;
        this.bookId            = bookId;
        this.bookTitle         = bookTitle;
        this.requesterUsername = requesterUsername;
        this.requesterName     = requesterName;
        this.requestDate       = requestDate;
        this.type              = type;
        this.status            = Status.PENDING;
        this.adminNote         = "";
    }

    // ── Getters ───────────────────────────────────────────────────────────────
    public String    getId()                { return id; }
    public String    getBookId()            { return bookId; }
    public String    getBookTitle()         { return bookTitle; }
    public String    getRequesterUsername() { return requesterUsername; }
    public String    getRequesterName()     { return requesterName; }
    public LocalDate getRequestDate()       { return requestDate; }
    public Type      getType()              { return type; }
    public Status    getStatus()            { return status; }
    public String    getAdminNote()         { return adminNote == null ? "" : adminNote; }

    public boolean isPending()  { return status == Status.PENDING; }
    public boolean isApproved() { return status == Status.APPROVED; }

    public String getTypeLabel() {
        return type == Type.BORROW ? "Borrow Request" : "PDF Access";
    }
    public String getStatusLabel() {
        return switch (status) {
            case PENDING  -> "Pending";
            case APPROVED -> "Approved";
            case DECLINED -> "Declined";
        };
    }

    // ── Setters ───────────────────────────────────────────────────────────────
    public void setStatus(Status s)    { this.status = s; }
    public void setAdminNote(String n) { this.adminNote = n == null ? "" : n; }
}
