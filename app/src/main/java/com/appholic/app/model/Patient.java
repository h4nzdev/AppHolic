package com.appholic.app.model;

public class Patient {

    private final String id;
    private String fullName;
    private String email;
    private String phone;
    private boolean reminder24Hours;
    private boolean reminder1Hour;
    private boolean followUpNotifications;

    public Patient(String id, String fullName, String email, String phone) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.reminder24Hours = true;
        this.reminder1Hour = true;
        this.followUpNotifications = true;
    }

    public String getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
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
