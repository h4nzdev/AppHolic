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
    private String patientId;
    private String patientName;
    private boolean checkedIn;
    private String clinicNotes;
    private long bookedAtMillis;
    private long checkedInAtMillis;
    private long completedAtMillis;
    private boolean pendingReschedule;
    private long requestedDateMillis;
    private String requestedTime;
    private String diagnosis;
    private String prescription;
    private double consultationFee;
    private double medicationFee;
    private String paymentMethod;
    private String receiptNumber;

    public Appointment(int id, DoctorClinic doctor, long dateMillis, String time,
                       String reason, Status status) {
        this(id, doctor, dateMillis, time, reason, status, "PH-20481", "Maya Chen");
    }

    public Appointment(int id, DoctorClinic doctor, long dateMillis, String time,
                       String reason, Status status, String patientId, String patientName) {
        this.id = id;
        this.doctor = doctor;
        this.dateMillis = dateMillis;
        this.time = time;
        this.reason = reason;
        this.status = status;
        this.patientId = patientId;
        this.patientName = patientName;
        this.checkedIn = false;
        this.clinicNotes = "";
        this.bookedAtMillis = System.currentTimeMillis();
        this.checkedInAtMillis = 0L;
        this.completedAtMillis = 0L;
        this.pendingReschedule = false;
        this.requestedDateMillis = 0L;
        this.requestedTime = "";
        this.diagnosis = "";
        this.prescription = "";
        this.consultationFee = 0.0;
        this.medicationFee = 0.0;
        this.paymentMethod = "Cash";
        this.receiptNumber = "";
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

    public String getPatientId() {
        return patientId;
    }

    public String getPatientName() {
        return patientName;
    }

    public boolean isCheckedIn() {
        return checkedIn;
    }

    public void setCheckedIn(boolean checkedIn) {
        this.checkedIn = checkedIn;
    }

    public String getClinicNotes() {
        return clinicNotes;
    }

    public void setClinicNotes(String clinicNotes) {
        this.clinicNotes = clinicNotes == null ? "" : clinicNotes;
    }

    public long getBookedAtMillis() {
        return bookedAtMillis;
    }

    public void setBookedAtMillis(long bookedAtMillis) {
        this.bookedAtMillis = bookedAtMillis;
    }

    public long getCheckedInAtMillis() {
        return checkedInAtMillis;
    }

    public void setCheckedInAtMillis(long checkedInAtMillis) {
        this.checkedInAtMillis = checkedInAtMillis;
    }

    public long getCompletedAtMillis() {
        return completedAtMillis;
    }

    public void setCompletedAtMillis(long completedAtMillis) {
        this.completedAtMillis = completedAtMillis;
    }

    public boolean isPendingReschedule() {
        return pendingReschedule;
    }

    public void setPendingReschedule(boolean pendingReschedule) {
        this.pendingReschedule = pendingReschedule;
    }

    public long getRequestedDateMillis() {
        return requestedDateMillis;
    }

    public void setRequestedDateMillis(long requestedDateMillis) {
        this.requestedDateMillis = requestedDateMillis;
    }

    public String getRequestedTime() {
        return requestedTime;
    }

    public void setRequestedTime(String requestedTime) {
        this.requestedTime = requestedTime == null ? "" : requestedTime;
    }

    public String getFormattedRequestedDate() {
        return DateUtils.formatShortDate(requestedDateMillis);
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis == null ? "" : diagnosis;
    }

    public String getPrescription() {
        return prescription;
    }

    public void setPrescription(String prescription) {
        this.prescription = prescription == null ? "" : prescription;
    }

    public double getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(double consultationFee) {
        this.consultationFee = Math.max(0.0, consultationFee);
    }

    public double getMedicationFee() {
        return medicationFee;
    }

    public void setMedicationFee(double medicationFee) {
        this.medicationFee = Math.max(0.0, medicationFee);
    }

    public double getTotalFee() {
        return consultationFee + medicationFee;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = (paymentMethod == null || paymentMethod.isEmpty()) ? "Cash" : paymentMethod;
    }

    public String getReceiptNumber() {
        return receiptNumber;
    }

    public void setReceiptNumber(String receiptNumber) {
        this.receiptNumber = receiptNumber == null ? "" : receiptNumber;
    }

    public boolean hasReceipt() {
        return status == Status.COMPLETED && receiptNumber != null && !receiptNumber.isEmpty();
    }

    public String getPatientInitials() {
        String[] parts = patientName.trim().split("\\s+");
        StringBuilder initials = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty() && initials.length() < 2) {
                initials.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return initials.length() == 0 ? "P" : initials.toString();
    }
}
