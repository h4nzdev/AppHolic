package com.appholic.app.model;

public class ClinicStaff {

    private final String id;
    private String name;
    private String role;
    private String clinicName;
    private String location;
    private final int doctorId;
    private final String email;
    private double defaultServiceFee;
    private boolean autoReminders;
    private boolean sameDayBooking;
    private boolean allowReschedule;

    public ClinicStaff(String id, String name, String role, String clinicName,
                       String location, int doctorId, String email) {
        this.id = id;
        this.name = name;
        this.role = role;
        this.clinicName = clinicName;
        this.location = location;
        this.doctorId = doctorId;
        this.email = email;
        this.defaultServiceFee = 500.0;
        this.autoReminders = true;
        this.sameDayBooking = true;
        this.allowReschedule = true;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public void setClinicName(String clinicName) {
        this.clinicName = clinicName;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public double getDefaultServiceFee() {
        return defaultServiceFee;
    }

    public void setDefaultServiceFee(double defaultServiceFee) {
        this.defaultServiceFee = Math.max(0.0, defaultServiceFee);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getRole() {
        return role;
    }

    public String getClinicName() {
        return clinicName;
    }

    public String getLocation() {
        return location;
    }

    public int getDoctorId() {
        return doctorId;
    }

    public String getEmail() {
        return email;
    }

    public boolean isAutoReminders() {
        return autoReminders;
    }

    public void setAutoReminders(boolean autoReminders) {
        this.autoReminders = autoReminders;
    }

    public boolean isSameDayBooking() {
        return sameDayBooking;
    }

    public void setSameDayBooking(boolean sameDayBooking) {
        this.sameDayBooking = sameDayBooking;
    }

    public boolean isAllowReschedule() {
        return allowReschedule;
    }

    public void setAllowReschedule(boolean allowReschedule) {
        this.allowReschedule = allowReschedule;
    }

    public String getInitials() {
        String[] parts = name.replace("Dr. ", "").trim().split("\\s+");
        StringBuilder initials = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty() && initials.length() < 2) {
                initials.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return initials.length() == 0 ? "CL" : initials.toString();
    }
}
