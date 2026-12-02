package com.appholic.app.model;

import com.appholic.app.util.DateUtils;

public class FollowUpItem {

    private final int id;
    private final String clinicName;
    private final String doctorName;
    private final String specialty;
    private final long recommendedDateMillis;
    private final String reason;
    private boolean booked;

    public FollowUpItem(int id, String clinicName, String doctorName, String specialty,
                        long recommendedDateMillis, String reason) {
        this.id = id;
        this.clinicName = clinicName;
        this.doctorName = doctorName;
        this.specialty = specialty;
        this.recommendedDateMillis = recommendedDateMillis;
        this.reason = reason;
        this.booked = false;
    }

    public int getId() {
        return id;
    }

    public String getClinicName() {
        return clinicName;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public String getSpecialty() {
        return specialty;
    }

    public long getRecommendedDateMillis() {
        return recommendedDateMillis;
    }

    public String getFormattedDate() {
        return DateUtils.formatFullDate(recommendedDateMillis);
    }

    public String getReason() {
        return reason;
    }

    public boolean isBooked() {
        return booked;
    }

    public void setBooked(boolean booked) {
        this.booked = booked;
    }
}
