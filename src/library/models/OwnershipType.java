package library.models;

/** Defines how the library acquired this book. */
public enum OwnershipType {
    PURCHASED("Purchased"),
    GIFT("Gift"),
    INHERITED("Inherited"),
    DONATED("Donated"),
    BORROWED_FROM_FRIEND("Borrowed from Friend");

    private final String label;

    OwnershipType(String label) { this.label = label; }

    @Override
    public String toString() { return label; }

    public static OwnershipType fromString(String text) {
        if (text == null || text.isBlank()) return PURCHASED;
        for (OwnershipType t : values()) {
            if (t.name().equalsIgnoreCase(text.trim()) || t.label.equalsIgnoreCase(text.trim())) {
                return t;
            }
        }
        return PURCHASED;
    }
}
