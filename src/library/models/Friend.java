package library.models;

/** Guest / Friend has read-only access to the basic catalogue. */
public class Friend extends Person {
    public Friend(String name) { super(name); }

    @Override public boolean canEditBooks()   { return false; }
    @Override public boolean canBorrowBooks() { return false; }
    @Override public boolean canViewPrices()  { return false; }
    @Override public String roleName()        { return "Guest"; }

    @Override
    public String[] tableColumns() {
        return new String[]{"Title", "Author", "Language", "Genre", "Availability"};
    }

    @Override
    public Object[] bookToRow(Book b) {
        return new Object[]{
            b.getTitle(), b.getAuthor(), b.getLanguage(), b.getGenre(), b.availabilityText()
        };
    }
}
