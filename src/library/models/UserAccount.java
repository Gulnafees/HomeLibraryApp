package library.models;

/** Stores credentials and profile for one application user. */
public class UserAccount {
    private final String username;
    private String passwordHash;
    private final String role;        // "Admin", "FamilyMember", "Guest"
    private final String displayName;
    private String securityQuestion;
    private String securityAnswerHash;

    public UserAccount(String username, String passwordHash,
                       String role, String displayName) {
        this.username     = username.trim().toLowerCase();
        this.passwordHash = passwordHash;
        this.role         = role;
        this.displayName  = displayName;
    }

    /** Creates the correct Person subclass for this account. */
    public Person toPerson() {
        return switch (role) {
            case "Admin"        -> new Admin(displayName);
            case "FamilyMember" -> new FamilyMember(displayName);
            default             -> new Friend(displayName);
        };
    }

    public String getUsername()           { return username; }
    public String getPasswordHash()       { return passwordHash; }
    public String getRole()               { return role; }
    public String getDisplayName()        { return displayName; }
    public String getSecurityQuestion()   { return securityQuestion; }
    public String getSecurityAnswerHash() { return securityAnswerHash; }

    public void setPasswordHash(String h)       { this.passwordHash = h; }
    public void setSecurityQuestion(String q)   { this.securityQuestion = q; }
    public void setSecurityAnswerHash(String h) { this.securityAnswerHash = h; }

    public boolean isAdmin() { return "Admin".equals(role); }
}
