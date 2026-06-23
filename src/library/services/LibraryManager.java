package library.services;

import library.models.*;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Central data manager for the home library.
 * Provides CRUD for books, search/filter, lending, and reporting.
 * Data is persisted to books.txt in tab-separated format.
 */
public class LibraryManager {

    private final ArrayList<Book> books = new ArrayList<>();
    private final HashMap<String, Book> byId = new HashMap<>();
    private final ArrayList<LendingRecord> lendingHistory = new ArrayList<>();
    private final ArrayList<Runnable> changeListeners = new ArrayList<>();

    private static final Pattern JSON_FIELD = Pattern.compile("\\\"([^\\\"]+)\\\"\\s*:\\s*(?:\\\"((?:\\\\.|[^\\\"\\\\])*)\\\"|([-+]?[0-9]+(?:\\.[0-9]+)?)|(true|false)|null)", Pattern.DOTALL);

    // ── Load / Save ──────────────────────────────────────────────────────────

    public void addChangeListener(Runnable listener) {
        if (listener != null && !changeListeners.contains(listener)) changeListeners.add(listener);
    }

    public void removeChangeListener(Runnable listener) {
        changeListeners.remove(listener);
    }

    private void fireChange() {
        for (Runnable listener : new ArrayList<>(changeListeners)) {
            try { listener.run(); }
            catch (Exception ignored) {}
        }
    }

    public void loadFromFile(Path path) throws IOException {
        books.clear();
        lendingHistory.clear();

        String text = readUnicodeFile(path);
        String[] lines = text.split("\\R");

        for (int i = 1; i < lines.length; i++) {
            String line = lines[i];
            if (line == null || line.isBlank()) continue;
            String[] p = line.split("\\t", -1);
            Book book = parseBook(p);
            if (book.getId().isBlank()) book.setId(nextBookId());
            books.add(book);

            // Rebuild lending record for borrowed books
            if (!book.getBorrowedBy().isBlank()) {
                LocalDate borrow = parseSafeDate(book.getBorrowDate(), LocalDate.now());
                LocalDate due    = parseSafeDate(book.getBorrowDate(), borrow).plusDays(14);
                lendingHistory.add(
                    LendingRecordFactory.active(book.getId(), book.getBorrowedBy(), borrow, due));
            }
        }
        rebuildIndex();
        sortBooks("ID");
        fireChange();
    }

    public void saveToFile(Path path) throws IOException {
        Files.createDirectories(path.getParent() == null ? Paths.get(".") : path.getParent());
        List<String> lines = new ArrayList<>();
        lines.add(String.join("\t",
            "Book_id","Title","Author","Language","Genre","Volumes","Copies",
            "Price (Rs)","Cupboard #","Shelf Name","Buyer/Owner",
            "Rating","Reading Status","Borrowed By","Borrow Date",
            "Ownership","CoverPath","PdfPath","PdfDriveUrl","Progress Percent"));

        for (Book b : books) {
            lines.add(String.join("\t",
                safe(b.getId()),           safe(b.getTitle()),       safe(b.getAuthor()),
                safe(b.getLanguage()),     safe(b.getGenre()),
                String.valueOf(b.getVolumes()), String.valueOf(b.getNoOfBooks()),
                String.valueOf(b.getPrice()),
                safe(b.getCupboard()),     safe(b.getShelfName()),   safe(b.getOwner()),
                safe(b.getRating()),       safe(b.getReadingStatus()),
                safe(b.getBorrowedBy()),   safe(b.getBorrowDate()),
                b.getOwnershipType().name(),
                safe(b.getCoverImagePath()), safe(b.getPdfPath()),
                safe(b.getPdfDriveUrl()), String.valueOf(b.getProgressPercent())));
        }
        Files.write(path, lines, StandardCharsets.UTF_8);
    }


    /** Exports the library as a portable TSV bundle (books only). */
    public String exportBooksBundle() {
        List<String> lines = new ArrayList<>();
        lines.add(String.join("	",
            "Book_id","Title","Author","Language","Genre","Volumes","Copies",
            "Price (Rs)","Cupboard #","Shelf Name","Buyer/Owner",
            "Rating","Reading Status","Borrowed By","Borrow Date",
            "Ownership","CoverPath","PdfPath","PdfDriveUrl","Progress Percent"));
        for (Book b : books) lines.add(serializeBook(b));
        return String.join(System.lineSeparator(), lines);
    }

    /**
     * Imports books from a supported bundle.
     * Supported formats: TSV, TXT, CSV, JSON (array or {"books": [...]})
     */
    public int importBooksBundle(String text, boolean replaceExisting) {
        if (text == null || text.isBlank()) return 0;

        List<Book> importedBooks = parseImportedBooks(text);
        if (importedBooks.isEmpty()) return 0;

        if (replaceExisting) {
            books.clear();
            lendingHistory.clear();
        }

        int imported = 0;
        for (Book book : importedBooks) {
            if (book.getId().isBlank()) book.setId(nextBookId());
            Book existing = findById(book.getId());
            if (existing == null) {
                books.add(book);
            } else {
                int idx = books.indexOf(existing);
                books.set(idx, book);
            }
            imported++;
        }
        rebuildIndex();
        sortBooks("ID");
        fireChange();
        return imported;
    }

    public int importBooksBundle(Path path, boolean replaceExisting) throws IOException {
        return importBooksBundle(readUnicodeFile(path), replaceExisting);
    }

    // ── CRUD ─────────────────────────────────────────────────────────────────

    public void addBook(Book book) {
        if (book.getId().isBlank()) book.setId(nextBookId());
        if (byId.containsKey(keyOf(book.getId()))) {
            throw new IllegalArgumentException("Book ID already exists: " + book.getId());
        }
        books.add(book);
        rebuildIndex();
        fireChange();
    }

    public void updateBook(Book updated) {
        Book existing = findById(updated.getId());
        if (existing == null) throw new IllegalArgumentException("Book not found: " + updated.getId());
        int idx = books.indexOf(existing);
        books.set(idx, updated);
        rebuildIndex();
        fireChange();
    }

    public void removeBook(String id) {
        Book book = findById(id);
        if (book == null) throw new IllegalArgumentException("Book not found: " + id);
        books.remove(book);
        rebuildIndex();
        fireChange();
    }

    // ── Queries ───────────────────────────────────────────────────────────────

    public Book findById(String id) {
        if (id == null || id.isBlank()) return null;
        return byId.get(keyOf(id));
    }

    public List<Book> getAllBooks() { return new ArrayList<>(books); }

    public List<Book> getBooksSorted(String sortBy) {
        List<Book> copy = new ArrayList<>(books);
        copy.sort(comparatorFor(sortBy));
        return copy;
    }

    public List<Book> searchAndFilter(String query, String genre, String language,
                                      String status, String availability, String owner,
                                      String shelf, String sortBy) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return books.stream()
            .filter(b -> matchesQuery(b, q))
            .filter(b -> isAll(genre)        || keyOf(b.getGenre()).contains(keyOf(genre)))
            .filter(b -> isAll(language)     || keyOf(b.getLanguage()).contains(keyOf(language)))
            .filter(b -> isAll(status)       || keyOf(b.getReadingStatus()).contains(keyOf(status)))
            .filter(b -> availabilityMatches(b, availability))
            .filter(b -> isAll(owner)        || keyOf(b.getOwner()).contains(keyOf(owner)))
            .filter(b -> isAll(shelf)        || keyOf(b.getShelfName()).contains(keyOf(shelf)))
            .sorted(comparatorFor(sortBy))
            .collect(Collectors.toList());
    }

    /** Returns books that have a PDF path set. */
    public List<Book> getBooksWithPdf() {
        return books.stream().filter(Book::hasPdf).collect(Collectors.toList());
    }

    /** Returns books matching a reading status. */
    public List<Book> getByReadingStatus(String status) {
        return books.stream()
            .filter(b -> b.getReadingStatus().equalsIgnoreCase(status))
            .collect(Collectors.toList());
    }

    // ── Lending ───────────────────────────────────────────────────────────────

    public void lendBook(String id, String borrower, LocalDate borrowDate, LocalDate dueDate) {
        Book book = findById(id);
        if (book == null)         throw new IllegalArgumentException("Book ID not found: " + id);
        if (borrower.isBlank())   throw new IllegalArgumentException("Borrower name is required.");
        if (!book.isAvailable())  throw new IllegalArgumentException("Book is already lent to: " + book.getBorrowedBy());

        book.setBorrowedBy(borrower);
        book.setBorrowDate(borrowDate.toString());
        lendingHistory.add(LendingRecordFactory.active(id, borrower, borrowDate, dueDate));
        rebuildIndex();
        fireChange();
    }

    public void returnBook(String id, LocalDate returnDate) {
        Book book = findById(id);
        if (book == null)        throw new IllegalArgumentException("Book ID not found: " + id);
        if (book.isAvailable())  throw new IllegalArgumentException("Book is not currently lent out.");

        String borrower = book.getBorrowedBy();
        LocalDate borrow = parseSafeDate(book.getBorrowDate(), returnDate);
        LocalDate due    = parseSafeDate(book.getBorrowDate(), borrow).plusDays(14);

        // Replace active record with returned record
        lendingHistory.removeIf(r -> r.getBookId().equalsIgnoreCase(id) && r.isActive());
        lendingHistory.add(LendingRecordFactory.returned(id, borrower, borrow, due, returnDate));

        book.setBorrowedBy("");
        book.setBorrowDate("");
        rebuildIndex();
        fireChange();
    }

    public List<LendingRecord> getLendingHistory()  { return new ArrayList<>(lendingHistory); }

    public List<LendingRecord> getActiveLending() {
        return lendingHistory.stream().filter(LendingRecord::isActive).collect(Collectors.toList());
    }

    public List<LendingRecord> getReturnedLending() {
        return lendingHistory.stream().filter(r -> !r.isActive()).collect(Collectors.toList());
    }

    // ── Statistics Helpers ───────────────────────────────────────────────────

    public int totalBooks()              { return books.size(); }
    public long availableBooks()         { return books.stream().filter(Book::isAvailable).count(); }
    public long lentBooks()              { return totalBooks() - availableBooks(); }
    public long booksWithStatus(String s){ return books.stream().filter(b -> b.getReadingStatus().equalsIgnoreCase(s)).count(); }
    public double totalValue()           { return books.stream().mapToDouble(Book::getPrice).sum(); }

    public Map<String, Integer> countByLanguage() { return countBy("language"); }
    public Map<String, Integer> countByGenre()    { return countBy("genre"); }
    public Map<String, Integer> countByStatus()   { return countBy("status"); }
    public Map<String, Integer> countByOwner()    { return countBy("owner"); }

    public Map<String, Integer> topAuthors(int limit) {
        return countBy("author").entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
            .limit(limit)
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                     (a, b) -> a, LinkedHashMap::new));
    }

    public List<Book> recentlyAdded(int count) {
        List<Book> copy = new ArrayList<>(books);
        Collections.reverse(copy);
        return copy.stream().limit(count).collect(Collectors.toList());
    }

    public List<String> uniqueValues(String field) {
        List<String> values = new ArrayList<>();
        for (Book b : books) {
            String v = switch (field) {
                case "genre"    -> b.getGenre();
                case "language" -> b.getLanguage();
                case "status"   -> b.getReadingStatus();
                case "owner"    -> b.getOwner();
                case "shelf"    -> b.getShelfName();
                default         -> "";
            };
            if (!v.isBlank() && !values.contains(v)) values.add(v);
        }
        Collections.sort(values);
        return values;
    }

    // ── ID Generation ─────────────────────────────────────────────────────────

    public String nextBookId() {
        int max = 0;
        for (Book b : books) {
            String digits = b.getId().replaceAll("\\D+", "");
            if (!digits.isBlank()) {
                try { max = Math.max(max, Integer.parseInt(digits)); }
                catch (NumberFormatException ignored) {}
            }
        }
        return "B_" + (max + 1);
    }

    // ── Report HTML ───────────────────────────────────────────────────────────

    public String buildReportHtml(Person user) {
        long total     = totalBooks();
        long available = availableBooks();
        long lent      = lentBooks();
        double value   = totalValue();
        double avg     = total == 0 ? 0 : value / total;

        StringBuilder sb = new StringBuilder();
        sb.append("<html><body style='font-family:Segoe UI,Arial;background:#f8faff;color:#1e293b;padding:20px;'>");
        sb.append("<h1 style='margin-top:0;color:#1e293b;'>Home Library Report</h1>");
        sb.append("<p style='color:#64748b;'><b>User:</b> ").append(html(user.getName()))
          .append("&nbsp;&nbsp;<b>Role:</b> ").append(html(user.roleName())).append("</p>");

        // Summary cards
        sb.append("<table cellpadding='14' cellspacing='8'><tr>");
        card(sb, "Total Books",  String.valueOf(total),     "#3b82f6");
        card(sb, "Available",    String.valueOf(available), "#22c55e");
        card(sb, "Lent Out",     String.valueOf(lent),      "#f59e0b");
        if (user.canViewPrices()) {
            card(sb, "Total Value", String.format(Locale.US, "Rs %.2f", value), "#8b5cf6");
        }
        sb.append("</tr></table><br>");

        if (user.canViewPrices()) {
            sb.append("<h2>Wealth Summary</h2>");
            sb.append("<table width='60%' cellpadding='8' cellspacing='0' border='1' style='border-collapse:collapse;border-color:#e2e8f0;'>");
            row(sb, "Total Collection Value", String.format(Locale.US, "Rs %.2f", value));
            row(sb, "Average Book Price",     String.format(Locale.US, "Rs %.2f", avg));
            row(sb, "Highest Priced Book",    highestPricedBook());
            sb.append("</table><br>");
        }

        appendHtmlTable(sb, "Books by Language",  countByLanguage());
        appendHtmlTable(sb, "Books by Genre",     countByGenre());
        appendHtmlTable(sb, "Books by Status",    countByStatus());
        appendHtmlTable(sb, "Top 10 Authors",     topAuthors(10));
        sb.append("</body></html>");
        return sb.toString();
    }

    // ── Private Helpers ───────────────────────────────────────────────────────

    private boolean matchesQuery(Book b, String q) {
        if (q.isBlank()) return true;
        String combined = String.join(" ", b.getId(), b.getTitle(), b.getAuthor(),
            b.getLanguage(), b.getGenre(), b.getCupboard(),
            b.getShelfName(), b.getOwner(), b.getReadingStatus(), b.getBorrowedBy());
        return combined.toLowerCase(Locale.ROOT).contains(q);
    }

    private boolean availabilityMatches(Book b, String av) {
        if (isAll(av)) return true;
        if ("Available".equalsIgnoreCase(av))  return b.isAvailable();
        if ("Lent Out".equalsIgnoreCase(av))   return !b.isAvailable();
        return true;
    }

    private Map<String, Integer> countBy(String field) {
        LinkedHashMap<String, Integer> map = new LinkedHashMap<>();
        for (Book b : books) {
            String v = switch (field) {
                case "language" -> b.getLanguage();
                case "genre"    -> b.getGenre();
                case "status"   -> b.getReadingStatus();
                case "author"   -> b.getAuthor();
                case "owner"    -> b.getOwner();
                default         -> "Other";
            };
            if (v == null || v.isBlank()) v = "Not Recorded";
            map.put(v, map.getOrDefault(v, 0) + 1);
        }
        return map;
    }

    private String highestPricedBook() {
        return books.stream()
            .max(Comparator.comparingDouble(Book::getPrice))
            .map(b -> b.getTitle() + " (Rs " + (int) b.getPrice() + ")")
            .orElse("None");
    }

    private void rebuildIndex() {
        byId.clear();
        for (Book b : books) byId.put(keyOf(b.getId()), b);
    }

    private void sortBooks(String sortBy) {
        books.sort(comparatorFor(sortBy));
    }

    private Comparator<Book> comparatorFor(String sortBy) {
        String s = sortBy == null ? "ID" : sortBy;
        return switch (s) {
            case "Title"      -> Comparator.comparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER);
            case "Author"     -> Comparator.comparing(Book::getAuthor, String.CASE_INSENSITIVE_ORDER);
            case "Language"   -> Comparator.comparing(Book::getLanguage, String.CASE_INSENSITIVE_ORDER);
            case "Genre"      -> Comparator.comparing(Book::getGenre, String.CASE_INSENSITIVE_ORDER);
            case "Price"      -> Comparator.comparingDouble(Book::getPrice);
            case "Volumes"    -> Comparator.comparingInt(Book::getVolumes);
            case "Status"     -> Comparator.comparing(Book::getReadingStatus, String.CASE_INSENSITIVE_ORDER);
            case "Owner"      -> Comparator.comparing(Book::getOwner, String.CASE_INSENSITIVE_ORDER);
            default -> Comparator.comparingInt((Book b) -> {
                try { return Integer.parseInt(b.getId().replaceAll("\\D+", "")); }
                catch (Exception e) { return 0; }
            });
        };
    }

    private Book parseBook(String[] p) {
        String typeStr = col(p, 15);
        OwnershipType type = OwnershipType.fromString(typeStr);
        if (type == null) type = parseDouble(col(p, 7)) > 0 ? OwnershipType.PURCHASED : OwnershipType.GIFT;

        Book book = BookFactory.create(type, col(p, 0), col(p, 1), col(p, 2));
        book.setLanguage(col(p, 3));
        book.setGenre(col(p, 4));
        book.setVolumes(parseInt(col(p, 5)));
        book.setNoOfBooks(parseInt(col(p, 6)));
        book.setPrice(parseDouble(col(p, 7)));
        book.setCupboard(col(p, 8));
        book.setShelfName(col(p, 9));
        book.setOwner(col(p, 10));
        book.setRating(col(p, 11));
        book.setReadingStatus(normalStatus(col(p, 12)));
        book.setBorrowedBy(col(p, 13));
        book.setBorrowDate(col(p, 14));
        book.setOwnershipType(type);
        book.setCoverImagePath(col(p, 16));
        book.setPdfPath(col(p, 17));
        book.setPdfDriveUrl(col(p, 18));
        book.setProgressPercent(parseInt(col(p, 19)));
        return book;
    }


    private String serializeBook(Book b) {
        return String.join("\t",
            safe(b.getId()),           safe(b.getTitle()),       safe(b.getAuthor()),
            safe(b.getLanguage()),     safe(b.getGenre()),
            String.valueOf(b.getVolumes()), String.valueOf(b.getNoOfBooks()),
            String.valueOf(b.getPrice()),
            safe(b.getCupboard()),     safe(b.getShelfName()),   safe(b.getOwner()),
            safe(b.getRating()),       safe(b.getReadingStatus()),
            safe(b.getBorrowedBy()),   safe(b.getBorrowDate()),
            b.getOwnershipType().name(),
            safe(b.getCoverImagePath()), safe(b.getPdfPath()),
            safe(b.getPdfDriveUrl()), String.valueOf(b.getProgressPercent()));
    }


    private List<Book> parseImportedBooks(String text) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty()) return Collections.emptyList();
        if (looksLikeJson(trimmed)) return parseJsonBooks(trimmed);
        return parseTabularBooks(trimmed);
    }

    private List<Book> parseTabularBooks(String text) {
        List<Book> result = new ArrayList<>();
        String[] lines = text.replace("\r", "\n").split("\\R");
        if (lines.length == 0) return result;

        int headerIndex = 0;
        while (headerIndex < lines.length && (lines[headerIndex] == null || lines[headerIndex].isBlank())) headerIndex++;
        if (headerIndex >= lines.length) return result;

        char delimiter = detectDelimiter(lines[headerIndex]);
        List<String> headers = splitDelimitedLine(lines[headerIndex], delimiter);
        if (headers.isEmpty()) return result;

        for (int i = headerIndex + 1; i < lines.length; i++) {
            String line = lines[i];
            if (line == null || line.isBlank()) continue;
            List<String> values = splitDelimitedLine(line, delimiter);
            Map<String, String> row = new LinkedHashMap<>();
            int width = Math.max(headers.size(), values.size());
            for (int c = 0; c < width; c++) {
                String header = c < headers.size() ? normalizeHeader(headers.get(c)) : "";
                if (header.isBlank()) continue;
                String value = c < values.size() ? values.get(c).trim() : "";
                row.put(header, value);
            }
            Book book = bookFromRow(row);
            if (book != null) result.add(book);
        }
        return result;
    }

    private List<Book> parseJsonBooks(String json) {
        List<Book> result = new ArrayList<>();
        for (String object : extractJsonObjects(json)) {
            Map<String, String> row = parseJsonObject(object);
            Book book = bookFromRow(row);
            if (book != null) result.add(book);
        }
        return result;
    }

    private List<String> extractJsonObjects(String json) {
        String trimmed = json == null ? "" : json.trim();
        if (trimmed.isEmpty()) return Collections.emptyList();

        if (trimmed.startsWith("{") && trimmed.contains("\"books\"")) {
            int arrStart = trimmed.indexOf('[');
            int arrEnd = trimmed.lastIndexOf(']');
            if (arrStart >= 0 && arrEnd > arrStart) {
                trimmed = trimmed.substring(arrStart, arrEnd + 1).trim();
            }
        }

        List<String> objects = new ArrayList<>();
        if (trimmed.startsWith("[")) {
            boolean inString = false;
            boolean escape = false;
            int depth = 0;
            int start = -1;
            for (int i = 0; i < trimmed.length(); i++) {
                char c = trimmed.charAt(i);
                if (escape) { escape = false; continue; }
                if (c == '\\' && inString) { escape = true; continue; }
                if (c == '"') { inString = !inString; continue; }
                if (inString) continue;
                if (c == '{') {
                    if (depth == 0) start = i;
                    depth++;
                } else if (c == '}') {
                    depth--;
                    if (depth == 0 && start >= 0) {
                        objects.add(trimmed.substring(start, i + 1));
                        start = -1;
                    }
                }
            }
        } else if (trimmed.startsWith("{")) {
            objects.add(trimmed);
        }
        return objects;
    }

    private Map<String, String> parseJsonObject(String jsonObject) {
        Map<String, String> row = new LinkedHashMap<>();
        Matcher matcher = JSON_FIELD.matcher(jsonObject);
        while (matcher.find()) {
            String key = normalizeHeader(matcher.group(1));
            String value = matcher.group(2) != null ? unescapeJson(matcher.group(2))
                         : matcher.group(3) != null ? matcher.group(3)
                         : matcher.group(4) != null ? matcher.group(4)
                         : "";
            row.put(key, value == null ? "" : value.trim());
        }
        return row;
    }

    private Book bookFromRow(Map<String, String> row) {
        if (row == null || row.isEmpty()) return null;

        String id       = first(row, "bookid", "id", "book");
        String title    = first(row, "title", "booktitle");
        String author   = first(row, "author");
        String language = first(row, "language");
        String genre    = first(row, "genre");
        String owner    = first(row, "buyerowner", "buyer", "owner");

        if (id.isBlank() && title.isBlank() && author.isBlank() && language.isBlank() && genre.isBlank()) {
            return null;
        }

        OwnershipType type = OwnershipType.fromString(first(row, "ownership", "ownershiptype", "type"));
        if (type == null) type = OwnershipType.PURCHASED;

        Book book = BookFactory.create(type, id, title, author);
        book.setLanguage(language);
        book.setGenre(genre);
        book.setVolumes(parseInt(first(row, "volumes", "volume")));
        book.setNoOfBooks(parseInt(first(row, "copies", "copy", "numberofbooks")));
        book.setPrice(parseDouble(first(row, "price", "price(rs)", "pricers", "cost")));
        book.setCupboard(first(row, "cupboard", "cupboard#", "cupboardnumber"));
        book.setShelfName(first(row, "shelfname", "shelf", "shelfno"));
        book.setOwner(owner);
        book.setRating(first(row, "rating"));
        book.setReadingStatus(normalStatus(first(row, "readingstatus", "status")));
        book.setBorrowedBy(first(row, "borrowedby", "borrower"));
        book.setBorrowDate(first(row, "borrowdate"));
        book.setOwnershipType(type);
        book.setCoverImagePath(first(row, "coverpath", "coverimagepath"));
        book.setPdfPath(first(row, "pdfpath"));
        book.setPdfDriveUrl(first(row, "pdfdriveurl", "driveurl", "googledriveurl"));
        book.setProgressPercent(parseInt(first(row, "progresspercent", "progress")));
        return book;
    }

    private List<String> splitDelimitedLine(String line, char delimiter) {
        List<String> cells = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        boolean escape = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (escape) {
                current.append(c);
                escape = false;
                continue;
            }
            if (inQuotes && c == '\\') {
                escape = true;
                continue;
            }
            if (c == '"') {
                inQuotes = !inQuotes;
                continue;
            }
            if (!inQuotes && c == delimiter) {
                cells.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        cells.add(current.toString());
        return cells;
    }

    private char detectDelimiter(String headerLine) {
        int tabs = countChar(headerLine, '\t');
        int commas = countChar(headerLine, ',');
        int pipes = countChar(headerLine, '|');
        int semis = countChar(headerLine, ';');
        if (tabs >= commas && tabs >= pipes && tabs >= semis) return '\t';
        if (commas >= pipes && commas >= semis) return ',';
        if (pipes >= semis) return '|';
        return ';';
    }

    private int countChar(String text, char ch) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) if (text.charAt(i) == ch) count++;
        return count;
    }

    private String normalizeHeader(String header) {
        return header == null ? "" : header.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "");
    }

    private String first(Map<String, String> row, String... keys) {
        for (String key : keys) {
            String value = row.get(normalizeHeader(key));
            if (value != null && !value.isBlank()) return value.trim();
        }
        return "";
    }

    private boolean looksLikeJson(String text) {
        return text.startsWith("{") || text.startsWith("[");
    }

    private String unescapeJson(String value) {
        StringBuilder out = new StringBuilder(value.length());
        boolean escape = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (escape) {
                switch (c) {
                    case '"' -> out.append('"');
                    case '\\' -> out.append('\\');
                    case '/' -> out.append('/');
                    case 'b' -> out.append('\b');
                    case 'f' -> out.append('\f');
                    case 'n' -> out.append('\n');
                    case 'r' -> out.append('\r');
                    case 't' -> out.append('\t');
                    default -> out.append(c);
                }
                escape = false;
            } else if (c == '\\') {
                escape = true;
            } else {
                out.append(c);
            }
        }
        if (escape) out.append('\\');
        return out.toString();
    }

    private String readUnicodeFile(Path path) throws IOException {
        byte[] data = Files.readAllBytes(path);
        Charset charset = StandardCharsets.UTF_8;
        if (data.length >= 2 && (data[0] & 0xff) == 0xff && (data[1] & 0xff) == 0xfe)
            charset = StandardCharsets.UTF_16LE;
        else if (data.length >= 2 && (data[0] & 0xff) == 0xfe && (data[1] & 0xff) == 0xff)
            charset = StandardCharsets.UTF_16BE;
        String text = new String(data, charset);
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') text = text.substring(1);
        return text;
    }

    private String col(String[] arr, int idx) {
        return (idx < arr.length && arr[idx] != null) ? arr[idx].trim() : "";
    }

    private int parseInt(String t) {
        try {
            if (t == null || t.isBlank()) return 0;
            String cleaned = t.replaceAll("[^0-9-]", "");
            if (cleaned.isBlank() || cleaned.equals("-")) return 0;
            return Integer.parseInt(cleaned);
        } catch (NumberFormatException e) { return 0; }
    }

    private double parseDouble(String t) {
        try {
            if (t == null || t.isBlank()) return 0;
            String cleaned = t.replaceAll("[^0-9,.-]", "").replace(",", "");
            if (cleaned.isBlank() || cleaned.equals("-") || cleaned.equals(".")) return 0;
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException e) { return 0; }
    }

    private LocalDate parseSafeDate(String text, LocalDate fallback) {
        try { return (text == null || text.isBlank()) ? fallback : LocalDate.parse(text.trim()); }
        catch (Exception e) { return fallback; }
    }

    private String normalStatus(String v) {
        if (v == null || v.isBlank()) return "Pending";
        if (v.equalsIgnoreCase("In Progress") || v.equalsIgnoreCase("In Reading")) return "Reading";
        return v.trim();
    }

    private boolean isAll(String v) {
        return v == null || v.isBlank() || v.equalsIgnoreCase("All");
    }

    private String keyOf(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    private String safe(String s) { return s == null ? "" : s; }

    // ── HTML helpers ──────────────────────────────────────────────────────────

    private void card(StringBuilder sb, String label, String value, String color) {
        sb.append("<td style='background:white;border:1px solid #e2e8f0;border-radius:8px;min-width:130px;padding:16px;'>");
        sb.append("<div style='font-size:11px;color:#64748b;text-transform:uppercase;letter-spacing:0.05em;'>").append(html(label)).append("</div>");
        sb.append("<div style='font-size:28px;font-weight:700;color:").append(color).append(";margin-top:4px;'>").append(html(value)).append("</div>");
        sb.append("</td>");
    }

    private void row(StringBuilder sb, String label, String value) {
        sb.append("<tr><td style='padding:8px;color:#64748b;'>").append(html(label)).append("</td>");
        sb.append("<td style='padding:8px;font-weight:600;'>").append(html(value)).append("</td></tr>");
    }

    private void appendHtmlTable(StringBuilder sb, String title, Map<String, Integer> map) {
        sb.append("<h2 style='color:#1e293b;margin-top:24px;'>").append(html(title)).append("</h2>");
        sb.append("<table width='70%' cellpadding='8' cellspacing='0' border='1' style='border-collapse:collapse;border-color:#e2e8f0;'>");
        sb.append("<tr style='background:#f8fafc;'><th align='left' style='padding:10px;color:#475569;'>Name</th>");
        sb.append("<th align='left' style='padding:10px;color:#475569;'>Count</th></tr>");
        map.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
            .forEach(e -> sb.append("<tr><td style='padding:8px;'>").append(html(e.getKey()))
                              .append("</td><td style='padding:8px;font-weight:600;'>").append(e.getValue()).append("</td></tr>"));
        sb.append("</table><br>");
    }

    private String html(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
