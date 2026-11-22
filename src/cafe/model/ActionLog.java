package cafe.model;

import java.time.LocalDateTime;

// This class holds one log entry of an action done in the app.
// It remembers who did it, what they did, and when.
public class ActionLog {
    // when the action happened
    private final LocalDateTime timestamp;
    // the name of the user who did it
    private final String username;
    // the role of the user (like admin or cashier)
    private final String roleLabel;
    // the short name of the action
    private final String action;
    // more info about the action
    private final String details;

    // make a new log entry with all the info
    public ActionLog(LocalDateTime timestamp, String username, String roleLabel, String action, String details) {
        this.timestamp = timestamp;
        this.username = username;
        this.roleLabel = roleLabel;
        this.action = action;
        this.details = details;
    }

    // get the time of the action
    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    // get the username
    public String getUsername() {
        return username;
    }

    // get the role label
    public String getRoleLabel() {
        return roleLabel;
    }

    // get the action name
    public String getAction() {
        return action;
    }

    // get the details of the action
    public String getDetails() {
        return details;
    }
}