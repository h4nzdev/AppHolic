package com.appholic.app.model;

public class DoctorClinic {

    private final int id;
    private final String doctorName;
    private final String specialty;
    private final String clinicName;
    private final String location;
    private final int avatarColor;
    private double serviceFee;

    public DoctorClinic(int id, String doctorName, String specialty, String clinicName,
                        String location, int avatarColor) {
        this(id, doctorName, specialty, clinicName, location, avatarColor, 500.0);
    }

    public DoctorClinic(int id, String doctorName, String specialty, String clinicName,
                        String location, int avatarColor, double serviceFee) {
        this.id = id;
        this.doctorName = doctorName;
        this.specialty = specialty;
        this.clinicName = clinicName;
        this.location = location;
        this.avatarColor = avatarColor;
        this.serviceFee = Math.max(0.0, serviceFee);
    }

    public double getServiceFee() {
        return serviceFee;
    }

    public void setServiceFee(double serviceFee) {
        this.serviceFee = Math.max(0.0, serviceFee);
    }

    public int getId() {
        return id;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public String getSpecialty() {
        return specialty;
    }

    public String getClinicName() {
        return clinicName;
    }

    public String getLocation() {
        return location;
    }

    public int getAvatarColor() {
        return avatarColor;
    }

    public String getInitials() {
        String[] parts = doctorName.replace("Dr. ", "").trim().split("\\s+");
        StringBuilder initials = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty() && initials.length() < 2) {
                initials.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return initials.length() == 0 ? "DR" : initials.toString();
    }
}
