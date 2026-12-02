package com.appholic.app.model;

import com.appholic.app.util.DateUtils;

public class Appointment {

    public enum Status {
        UPCOMING,
        COMPLETED,
        CANCELLED
    }

    private final int id;
    private DoctorClinic doctor;
    private long dateMillis;
    private String time;
    private String reason;
    private Status status;

    public Appointment(int id, DoctorClinic doctor, long dateMillis, String time,
                       String reason, Status status) {
        this.id = id;
        this.doctor = doctor;
        this.dateMillis = dateMillis;
        this.time = time;
        this.reason = reason;
        this.status = status;
    }

    public int getId() {
        return id;
    }

    public DoctorClinic getDoctor() {
        return doctor;
    }

    public void setDoctor(DoctorClinic doctor) {
        this.doctor = doctor;
    }

    public long getDateMillis() {
        return dateMillis;
    }

    public void setDateMillis(long dateMillis) {
        this.dateMillis = dateMillis;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public String getFormattedDate() {
        return DateUtils.formatShortDate(dateMillis);
    }

    public String getFormattedFullDate() {
        return DateUtils.formatFullDate(dateMillis);
    }
}
