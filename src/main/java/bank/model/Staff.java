package bank.model;

import bank.util.PasswordUtil;

/** A bank employee who approves applications, searches accounts and pays interest. */
public class Staff {
    private final int staffId;
    private final String fullName;
    private final String username; // stored as a hash
    private final String passwordHash;

    public Staff(int staffId, String fullName, String username, String passwordHash) {
        this.staffId = staffId;
        this.fullName = fullName;
        this.username = username;
        this.passwordHash = passwordHash;
    }

    public int getStaffId() {
        return staffId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean checkPassword(String password) {
        return PasswordUtil.verify(password, passwordHash);
    }
}
