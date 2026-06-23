package library.models;

import java.time.LocalDate;

/** Abstract base for all lending records (active and historical). */
public abstract class LendingRecord {
    private final String bookId;
    private final String borrowerName;
    private final LocalDate borrowDate;
    private final LocalDate dueDate;

    public LendingRecord(String bookId, String borrowerName,
                         LocalDate borrowDate, LocalDate dueDate) {
        this.bookId       = bookId == null ? "" : bookId.trim();
        this.borrowerName = borrowerName == null ? "" : borrowerName.trim();
        this.borrowDate   = borrowDate;
        this.dueDate      = dueDate;
    }

    public abstract String statusText();
    public abstract boolean isActive();

    public String getBookId()       { return bookId; }
    public String getBorrowerName() { return borrowerName; }
    public LocalDate getBorrowDate(){ return borrowDate; }
    public LocalDate getDueDate()   { return dueDate; }

    public String getBorrowDateText() {
        return borrowDate == null ? "" : borrowDate.toString();
    }
    public String getDueDateText() {
        return dueDate == null ? "" : dueDate.toString();
    }
}


/** A currently active loan. Knows whether it is overdue. */
class ActiveLendingRecord extends LendingRecord {
    public ActiveLendingRecord(String bookId, String borrowerName,
                               LocalDate borrowDate, LocalDate dueDate) {
        super(bookId, borrowerName, borrowDate, dueDate);
    }

    @Override
    public String statusText() {
        if (getDueDate() != null && LocalDate.now().isAfter(getDueDate())) {
            long days = LocalDate.now().toEpochDay() - getDueDate().toEpochDay();
            return "Overdue (" + days + " days)";
        }
        return "Active";
    }

    @Override public boolean isActive() { return true; }
}


/** A completed/returned loan with a return date. */
class ReturnedLendingRecord extends LendingRecord {
    private final LocalDate returnDate;

    public ReturnedLendingRecord(String bookId, String borrowerName,
                                 LocalDate borrowDate, LocalDate dueDate,
                                 LocalDate returnDate) {
        super(bookId, borrowerName, borrowDate, dueDate);
        this.returnDate = returnDate;
    }

    @Override
    public String statusText() {
        return returnDate == null ? "Returned" : "Returned " + returnDate;
    }

    public LocalDate getReturnDate() { return returnDate; }
    @Override public boolean isActive() { return false; }
}
