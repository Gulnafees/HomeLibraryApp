package library.models;

/**
 * Abstract base class for all book types.
 * Represents a physical or digital book in the home library.
 */
public abstract class Book {

    private String id;
    private String title;
    private String author;
    private String language = "";
    private String genre = "";
    private int volumes = 1;
    private int noOfBooks = 1;
    private double price = 0;
    private String cupboard = "";
    private String shelfName = "";
    private String owner = "";
    private String rating = "";
    private String readingStatus = "Pending";
    private String borrowedBy = "";
    private String borrowDate = "";
    private OwnershipType ownershipType = OwnershipType.PURCHASED;

    // New fields for cover image and PDF
    private String coverImagePath = "";
    private String pdfPath        = "";
    private String pdfDriveUrl    = "";   // Google Drive shareable link
    private int    progressPercent = 0;     // Personal reading progress (0–100)

    public Book(String id, String title, String author) {
        this.id = clean(id);
        this.title = clean(title);
        this.author = clean(author);
    }

    /** Each subclass declares its source/type label. */
    public abstract String sourceLabel();

    /** Returns true if no one currently has this book borrowed. */
    public boolean isAvailable() {
        return borrowedBy == null || borrowedBy.isBlank();
    }

    /** Returns true if a local PDF file is linked to this book. */
    public boolean hasPdf() {
        return pdfPath != null && !pdfPath.isBlank();
    }

    /** Returns true if a Google Drive link is set for this book. */
    public boolean hasDriveLink() {
        return pdfDriveUrl != null && !pdfDriveUrl.isBlank();
    }

    /** Returns true if a cover image is linked to this book. */
    public boolean hasCover() {
        return coverImagePath != null && !coverImagePath.isBlank();
    }

    /** Combines cupboard and shelf for display. */
    public String locationText() {
        String cup = (cupboard == null || cupboard.isBlank()) ? "-" : "Cupboard " + cupboard;
        String shelf = (shelfName == null || shelfName.isBlank()) ? "-" : shelfName;
        return cup + " / " + shelf;
    }

    /** Returns availability as a display string. */
    public String availabilityText() {
        return isAvailable() ? "Available" : "Lent Out";
    }

    /** Returns progress as a display string. */
    public String progressText() {
        return progressPercent <= 0 ? "Not started" : progressPercent >= 100 ? "Completed" : progressPercent + "%";
    }

    /** Deep copy constructor. */
    public Book copyFrom(Book other) {
        this.language = other.language;
        this.genre = other.genre;
        this.volumes = other.volumes;
        this.noOfBooks = other.noOfBooks;
        this.price = other.price;
        this.cupboard = other.cupboard;
        this.shelfName = other.shelfName;
        this.owner = other.owner;
        this.rating = other.rating;
        this.readingStatus = other.readingStatus;
        this.borrowedBy = other.borrowedBy;
        this.borrowDate = other.borrowDate;
        this.ownershipType = other.ownershipType;
        this.coverImagePath = other.coverImagePath;
        this.pdfPath        = other.pdfPath;
        this.pdfDriveUrl    = other.pdfDriveUrl;
        this.progressPercent = other.progressPercent;
        return this;
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public String getId()              { return id; }
    public String getTitle()           { return title; }
    public String getAuthor()          { return author; }
    public String getLanguage()        { return language; }
    public String getGenre()           { return genre; }
    public int getVolumes()            { return volumes; }
    public int getNoOfBooks()          { return noOfBooks; }
    public double getPrice()           { return price; }
    public String getCupboard()        { return cupboard; }
    public String getShelfName()       { return shelfName; }
    public String getOwner()           { return owner; }
    public String getRating()          { return rating; }
    public String getReadingStatus()   { return readingStatus; }
    public String getBorrowedBy()      { return borrowedBy; }
    public String getBorrowDate()      { return borrowDate; }
    public OwnershipType getOwnershipType() { return ownershipType; }
    public String getCoverImagePath()  { return coverImagePath; }
    public String getPdfPath()         { return pdfPath; }
    public String getPdfDriveUrl()     { return pdfDriveUrl; }
    public int getProgressPercent()    { return progressPercent; }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void setId(String id)                         { this.id = clean(id); }
    public void setTitle(String title)                   { this.title = clean(title); }
    public void setAuthor(String author)                 { this.author = clean(author); }
    public void setLanguage(String language)             { this.language = clean(language); }
    public void setGenre(String genre)                   { this.genre = clean(genre); }
    public void setVolumes(int volumes)                  { this.volumes = Math.max(volumes, 0); }
    public void setNoOfBooks(int noOfBooks)              { this.noOfBooks = Math.max(noOfBooks, 0); }
    public void setPrice(double price)                   { this.price = Math.max(price, 0); }
    public void setCupboard(String cupboard)             { this.cupboard = clean(cupboard); }
    public void setShelfName(String shelfName)           { this.shelfName = clean(shelfName); }
    public void setOwner(String owner)                   { this.owner = clean(owner); }
    public void setRating(String rating)                 { this.rating = clean(rating); }
    public void setReadingStatus(String readingStatus)   { this.readingStatus = clean(readingStatus); }
    public void setBorrowedBy(String borrowedBy)         { this.borrowedBy = clean(borrowedBy); }
    public void setBorrowDate(String borrowDate)         { this.borrowDate = clean(borrowDate); }
    public void setOwnershipType(OwnershipType type)     { this.ownershipType = type; }
    public void setCoverImagePath(String path)           { this.coverImagePath = clean(path); }
    public void setPdfPath(String path)                  { this.pdfPath = clean(path); }
    public void setPdfDriveUrl(String url)               { this.pdfDriveUrl = clean(url); }
    public void setProgressPercent(int progressPercent)  { this.progressPercent = Math.min(100, Math.max(0, progressPercent)); }

    /** Trims and null-guards strings. */
    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    @Override
    public String toString() {
        return "[" + id + "] " + title + " by " + author;
    }
}
