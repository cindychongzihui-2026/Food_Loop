package model;

import util.PasswordUtil;

public abstract class User {

    private final String userId;
    private String name;
    private String email;
    private String passwordHash;
    private boolean active;

    public User(String userId, String name, String email,
                String passwordHash, boolean active) {

        this.userId = userId;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.active = active;
    }

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public boolean isActive() {
        return active;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    // Verify the entered password
    public boolean verifyPassword(String password) {
        return PasswordUtil.verifyPassword(password, passwordHash);
    }

    // Update password hash and return the previous hash
    public String updatePasswordHash(String newHash) {

        String oldHash = this.passwordHash;

        this.passwordHash = newHash;

        return oldHash;
    }

    // Convert user information into a text-file record
    public String toDataRecord(String roleFields) {

        return userId + "|"
                + getRole() + "|"
                + name + "|"
                + email + "|"
                + passwordHash + "|"
                + active + "|"
                + roleFields;
    }

    public abstract String getRole();
}
