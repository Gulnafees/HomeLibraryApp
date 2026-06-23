package library.models;

/** A book that was purchased from a store or online. */
public class PurchasedBook extends Book {
    public PurchasedBook(String id, String title, String author) {
        super(id, title, author);
        setOwnershipType(OwnershipType.PURCHASED);
    }

    @Override
    public String sourceLabel() { return "Purchased"; }
}
