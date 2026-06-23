package library.models;

import java.util.Locale;

/** Admin has full access to all features. */
public class Admin extends Person {
    public Admin(String name) { super(name); }

    @Override public boolean canEditBooks()   { return true; }
    @Override public boolean canBorrowBooks() { return true; }
    @Override public boolean canViewPrices()  { return true; }
    @Override public String roleName()        { return "Admin"; }

    @Override
    public String[] tableColumns() {
        return new String[]{
            "ID", "Title", "Author", "Language", "Genre",
            "Volumes", "Copies", "Price (Rs)", "Cupboard", "Shelf",
            "Owner", "Status", "Availability", "Borrowed By", "Borrow Date", "Ownership"
        };
    }

    @Override
    public Object[] bookToRow(Book b) {
        return new Object[]{
            b.getId(), b.getTitle(), b.getAuthor(), b.getLanguage(), b.getGenre(),
            b.getVolumes(), b.getNoOfBooks(),
            String.format(Locale.US, "%.0f", b.getPrice()),
            b.getCupboard(), b.getShelfName(), b.getOwner(),
            b.getReadingStatus(), b.availabilityText(),
            b.getBorrowedBy(), b.getBorrowDate(), b.getOwnershipType()
        };
    }
}
