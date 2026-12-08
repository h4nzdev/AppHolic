package com.appholic.app.model;

import com.appholic.app.util.DateUtils;

public class PatientDocument {

    private final int id;
    private final String patientId;
    private final String title;
    private final String category;
    private final String notes;
    private final String fileName;
    private final long addedAtMillis;

    public PatientDocument(int id, String patientId, String title, String category,
                           String notes, String fileName, long addedAtMillis) {
        this.id = id;
        this.patientId = patientId == null ? "" : patientId;
        this.title = title == null ? "" : title;
        this.category = category == null ? "General" : category;
        this.notes = notes == null ? "" : notes;
        this.fileName = fileName == null ? "" : fileName;
        this.addedAtMillis = addedAtMillis;
    }

    public int getId() {
        return id;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getTitle() {
        return title;
    }

    public String getCategory() {
        return category;
    }

    public String getNotes() {
        return notes;
    }

    public String getFileName() {
        return fileName;
    }

    public long getAddedAtMillis() {
        return addedAtMillis;
    }

    public String getFormattedDate() {
        return DateUtils.formatDateTime(addedAtMillis);
    }
}
