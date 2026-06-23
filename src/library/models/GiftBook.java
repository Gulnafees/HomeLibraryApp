package library.models;

/** A book received as a gift, donation, or inheritance. */
public class GiftBook extends Book {
    public GiftBook(String id, String title, String author) {
        super(id, title, author);
        setOwnershipType(OwnershipType.GIFT);
    }

    @Override
    public String sourceLabel() { return "Gift / Donation"; }
}
