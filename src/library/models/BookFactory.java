package library.models;

/** Factory that instantiates the correct Book subclass. */
public class BookFactory {
    private BookFactory() {}

    public static Book create(OwnershipType type, String id, String title, String author) {
        if (type == OwnershipType.GIFT
                || type == OwnershipType.DONATED
                || type == OwnershipType.INHERITED) {
            return new GiftBook(id, title, author);
        }
        return new PurchasedBook(id, title, author);
    }

    /** Convenience overload: create with string ownership type. */
    public static Book create(String typeStr, String id, String title, String author) {
        return create(OwnershipType.fromString(typeStr), id, title, author);
    }
}
