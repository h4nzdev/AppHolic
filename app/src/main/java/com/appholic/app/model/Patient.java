package com.appholic.app.model;

public class Patient {

    private final String id;
    private String fullName;
    private String email;
    private String phone;
    private String password;
    private boolean reminder24Hours;
    private boolean reminder1Hour;
    private boolean followUpNotifications;

    public Patient(String id, String fullName, String email, String phone) {
        this(id, fullName, email, phone, "");
    }

    public Patient(String id, String fullName, String email, String phone, String password) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.password = password == null ? "" : password;
        this.reminder24Hours = true;
        this.reminder1Hour = true;
        this.followUpNotifications = true;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password == null ? "" : password;
    }

    public String getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getFirstName() {
        if (fullName == null || fullName.trim().isEmpty()) {
            return "Patient";
        }
        String[] parts = fullName.trim().split("\\s+");
        return parts[0];
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public boolean isReminder24Hours() {
        return reminder24Hours;
    }

    public void setReminder24Hours(boolean reminder24Hours) {
        this.reminder24Hours = reminder24Hours;
    }

    public boolean isReminder1Hour() {
        return reminder1Hour;
    }

    public void setReminder1Hour(boolean reminder1Hour) {
        this.reminder1Hour = reminder1Hour;
    }

    public boolean isFollowUpNotifications() {
        return followUpNotifications;
    }

    public void setFollowUpNotifications(boolean followUpNotifications) {
        this.followUpNotifications = followUpNotifications;
    }

    public String getInitials() {
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder initials = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty() && initials.length() < 2) {
                initials.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return initials.length() == 0 ? "P" : initials.toString();
    }
}
