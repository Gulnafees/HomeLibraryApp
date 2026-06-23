package library.models;

/** Abstract base class for all user roles. */
public abstract class Person {
    private final String name;

    public Person(String name) {
        this.name = (name == null || name.isBlank()) ? "Unknown" : name.trim();
    }

    public String getName()                 { return name; }
    public abstract boolean canEditBooks();
    public abstract boolean canBorrowBooks();
    public abstract boolean canViewPrices();
    public abstract String roleName();

    /** Returns column headers visible to this role in the book table. */
    public abstract String[] tableColumns();

    /** Returns data values from a Book for this role's view. */
    public abstract Object[] bookToRow(Book book);

    @Override
    public String toString() { return name + " (" + roleName() + ")"; }
}
