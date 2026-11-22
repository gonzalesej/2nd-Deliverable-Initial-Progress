package cafe.model;

// This class is one user of the app.
// It has the id, username, password, full name, role, and if the account is enabled.
public class User {
    // the id of the user (it cannot change)
    private final String userId;
    // the username used to log in (it cannot change)
    private final String username;
    // the password after it was hashed (not the real password)
    private String passwordHash;
    // the full name of the user
    private String fullName;
    // the role of the user
    private Role role;
    // true if the user can log in, false if the account is turned off
    private boolean enabled;

    // make a new user with all the info
    public User(String userId, String username, String passwordHash, String fullName, Role role, boolean enabled) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.enabled = enabled;
    }

    // get the user id
    public String getUserId() {
        return userId;
    }

    // get the username
    public String getUsername() {
        return username;
    }

    // get the password hash
    public String getPasswordHash() {
        return passwordHash;
    }

    // change the password hash
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    // get the full name
    public String getFullName() {
        return fullName;
    }

    // change the full name
    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    // get the role
    public Role getRole() {
        return role;
    }

    // change the role
    public void setRole(Role role) {
        this.role = role;
    }

    // check if the account is enabled
    public boolean isEnabled() {
        return enabled;
    }

    // turn the account on or off
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}