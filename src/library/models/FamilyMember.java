package library.models;

/** Family member can borrow books but cannot edit the catalogue. */
public class FamilyMember extends Person {
    public FamilyMember(String name) { super(name); }

    @Override public boolean canEditBooks()   { return false; }
    @Override public boolean canBorrowBooks() { return true; }
    @Override public boolean canViewPrices()  { return false; }
    @Override public String roleName()        { return "Family Member"; }

    @Override
    public String[] tableColumns() {
        return new String[]{
            "ID", "Title", "Author", "Language", "Genre",
            "Volumes", "Copies", "Cupboard", "Shelf", "Status", "Availability"
        };
    }

    @Override
    public Object[] bookToRow(Book b) {
        return new Object[]{
            b.getId(), b.getTitle(), b.getAuthor(), b.getLanguage(), b.getGenre(),
            b.getVolumes(), b.getNoOfBooks(),
            b.getCupboard(), b.getShelfName(),
            b.getReadingStatus(), b.availabilityText()
        };
    }
}
