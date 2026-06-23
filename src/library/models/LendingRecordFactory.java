package library.models;

import java.time.LocalDate;

/** Factory for creating lending records. */
public class LendingRecordFactory {
    private LendingRecordFactory() {}

    public static LendingRecord active(String bookId, String borrower,
                                       LocalDate borrowDate, LocalDate dueDate) {
        return new ActiveLendingRecord(bookId, borrower, borrowDate, dueDate);
    }

    public static LendingRecord returned(String bookId, String borrower,
                                         LocalDate borrowDate, LocalDate dueDate,
                                         LocalDate returnDate) {
        return new ReturnedLendingRecord(bookId, borrower, borrowDate, dueDate, returnDate);
    }
}
