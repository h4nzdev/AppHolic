package com.appholic.app.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.appholic.app.model.Appointment;
import com.appholic.app.model.ClinicStaff;
import com.appholic.app.model.DoctorClinic;
import com.appholic.app.model.FollowUpItem;
import com.appholic.app.model.Patient;
import com.appholic.app.model.PatientDocument;
import com.appholic.app.util.DateUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Local JSON storage backed by Android SharedPreferences:
 * - "appholic_storage": persistent JSON store (users, appointments, follow-ups, blocked slots)
 * - "appholic_session": active user session (user_id, role)
 */
public class MockDataRepository {

    public static final String ROLE_PATIENT = "patient";
    public static final String ROLE_CLINIC = "clinic";
    public static final int MAX_ACTIVE_BOOKINGS_PER_PATIENT = 3;

    private static final String PREF_STORAGE = "appholic_storage";
    private static final String PREF_SESSION = "appholic_session";

    private static final String KEY_USERS = "users_json";
    private static final String KEY_APPOINTMENTS = "appointments_json";
    private static final String KEY_FOLLOW_UPS = "follow_ups_json";
    private static final String KEY_BLOCKED_SLOTS = "blocked_slots_json";
    private static final String KEY_CUSTOM_SLOTS = "custom_slots_json";
    private static final String KEY_UNAVAILABLE_DATES = "unavailable_dates_json";
    private static final String KEY_DOCTORS = "doctors_json";
    private static final String KEY_DOCUMENTS = "documents_json";

    private static final String KEY_SESSION_USER_ID = "session_user_id";
    private static final String KEY_SESSION_ROLE = "session_role";

    private static MockDataRepository instance;

    private final SharedPreferences storagePrefs;
    private final SharedPreferences sessionPrefs;

    private final List<DoctorClinic> doctors = new ArrayList<>();
    private final List<String> timeSlots = new ArrayList<>();
    private final List<Patient> patients = new ArrayList<>();
    private final List<Appointment> appointments = new ArrayList<>();
    private final List<FollowUpItem> followUps = new ArrayList<>();
    private final List<PatientDocument> patientDocuments = new ArrayList<>();
    private final Map<String, Set<String>> blockedSlotsByDate = new HashMap<>();
    private final Map<String, List<String>> customSlotsByDate = new HashMap<>();
    private final Set<String> unavailableDates = new HashSet<>();

    private ClinicStaff currentClinicStaff;
    private String clinicPassword = "";
    private Patient currentPatient;

    private int nextAppointmentId = 1;
    private int nextFollowUpId = 1;
    private int nextPatientSeq = 10001;
    private int nextDoctorId = 10;
    private int nextDocumentId = 1;

    private MockDataRepository(Context context) {
        Context appContext = context.getApplicationContext();
        this.storagePrefs = appContext.getSharedPreferences(PREF_STORAGE, Context.MODE_PRIVATE);
        this.sessionPrefs = appContext.getSharedPreferences(PREF_SESSION, Context.MODE_PRIVATE);

        seedCatalog();
        loadFromStorage();
        restoreSession();
    }

    public static synchronized void init(Context context) {
        if (instance == null) {
            instance = new MockDataRepository(context);
        }
    }

    public static synchronized MockDataRepository getInstance() {
        if (instance == null) {
            throw new IllegalStateException("MockDataRepository.init(context) must be called first.");
        }
        return instance;
    }

    private void seedCatalog() {
        Collections.addAll(timeSlots,
                "09:00 AM", "10:30 AM", "11:15 AM",
                "01:30 PM", "02:45 PM", "03:00 PM",
                "04:15 PM", "05:00 PM", "06:30 PM");
    }

    private void seedDefaultDoctors() {
        doctors.clear();
        doctors.add(new DoctorClinic(1, "Dr. Aisha Rahman", "General Medicine",
                "Riverside Family Clinic", "Riverside · 2.4 km", 0xFFA3FAEF, 500.0));
        doctors.add(new DoctorClinic(2, "Dr. Daniel Okafor", "Cardiology",
                "Northgate Medical Centre", "Northgate · 4.1 km", 0xFFFFE6CC, 850.0));
        doctors.add(new DoctorClinic(3, "Dr. Sofia Alvarez", "Pediatrics",
                "Little Bloom Clinic", "Midtown · 1.8 km", 0xFFDEE8FF, 600.0));
        doctors.add(new DoctorClinic(4, "Dr. Wei Lin", "Dermatology",
                "ClearSkin Clinic", "Eastside · 5.0 km", 0xFF9CF2E8, 750.0));
        doctors.add(new DoctorClinic(5, "Dr. Priya Nair", "Women's Health",
                "Harbour Health Clinic", "Harbour · 3.2 km", 0xFFFFE6CC, 700.0));
        doctors.add(new DoctorClinic(6, "Dr. Marcus Lee", "Orthopaedics",
                "Summit Orthopaedic Clinic", "Summit · 6.3 km", 0xFFDEE8FF, 900.0));
        saveDoctors();
    }

    // ==================== Storage Load / Save ====================

    private void loadFromStorage() {
        loadDoctors();
        loadUsers();
        loadAppointments();
        loadFollowUps();
        loadBlockedSlots();
        loadCustomSlots();
        loadUnavailableDates();
        loadDocuments();
    }

    private void loadUsers() {
        patients.clear();
        String raw = storagePrefs.getString(KEY_USERS, null);
        if (raw == null) {
            // Seed only the 1 default clinic account; zero mock patients.
            currentClinicStaff = new ClinicStaff(
                    "CL-101",
                    "Dr. Aisha Rahman",
                    "Lead Physician · General Medicine",
                    "Riverside Family Clinic",
                    "Riverside · 2.4 km",
                    1,
                    "clinic@appholic.com"
            );
            clinicPassword = "clinic1234";
            saveUsers();
            return;
        }

        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                String role = obj.optString("role", ROLE_PATIENT);
                if (ROLE_CLINIC.equals(role)) {
                    currentClinicStaff = new ClinicStaff(
                            obj.optString("id", "CL-101"),
                            obj.optString("fullName", "Dr. Aisha Rahman"),
                            obj.optString("staffRole", "Lead Physician · General Medicine"),
                            obj.optString("clinicName", "Riverside Family Clinic"),
                            obj.optString("location", "Riverside · 2.4 km"),
                            obj.optInt("doctorId", 1),
                            obj.optString("email", "clinic@appholic.com")
                    );
                    currentClinicStaff.setAutoReminders(obj.optBoolean("autoReminders", true));
                    currentClinicStaff.setSameDayBooking(obj.optBoolean("sameDayBooking", true));
                    currentClinicStaff.setAllowReschedule(obj.optBoolean("allowReschedule", true));
                    currentClinicStaff.setDefaultServiceFee(obj.optDouble("defaultServiceFee", 500.0));
                    clinicPassword = obj.optString("password", "clinic1234");
                } else {
                    String id = obj.optString("id", "PH-" + nextPatientSeq++);
                    Patient p = new Patient(
                            id,
                            obj.optString("fullName", ""),
                            obj.optString("email", ""),
                            obj.optString("phone", ""),
                            obj.optString("password", "")
                    );
                    p.setReminder24Hours(obj.optBoolean("reminder24Hours", true));
                    p.setReminder1Hour(obj.optBoolean("reminder1Hour", true));
                    p.setFollowUpNotifications(obj.optBoolean("followUpNotifications", true));
                    patients.add(p);
                    if (id.startsWith("PH-")) {
                        try {
                            int seq = Integer.parseInt(id.substring(3));
                            if (seq >= nextPatientSeq) {
                                nextPatientSeq = seq + 1;
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
        } catch (JSONException ignored) {
        }

        if (currentClinicStaff == null) {
            currentClinicStaff = new ClinicStaff(
                    "CL-101",
                    "Dr. Aisha Rahman",
                    "Lead Physician · General Medicine",
                    "Riverside Family Clinic",
                    "Riverside · 2.4 km",
                    1,
                    "clinic@appholic.com"
            );
            clinicPassword = "clinic1234";
            saveUsers();
        }
    }

    public void saveUsers() {
        JSONArray array = new JSONArray();
        try {
            if (currentClinicStaff != null) {
                JSONObject clinic = new JSONObject();
                clinic.put("id", currentClinicStaff.getId());
                clinic.put("role", ROLE_CLINIC);
                clinic.put("fullName", currentClinicStaff.getName());
                clinic.put("staffRole", currentClinicStaff.getRole());
                clinic.put("clinicName", currentClinicStaff.getClinicName());
                clinic.put("location", currentClinicStaff.getLocation());
                clinic.put("doctorId", currentClinicStaff.getDoctorId());
                clinic.put("email", currentClinicStaff.getEmail());
                clinic.put("password", clinicPassword);
                clinic.put("autoReminders", currentClinicStaff.isAutoReminders());
                clinic.put("sameDayBooking", currentClinicStaff.isSameDayBooking());
                clinic.put("allowReschedule", currentClinicStaff.isAllowReschedule());
                clinic.put("defaultServiceFee", currentClinicStaff.getDefaultServiceFee());
                array.put(clinic);
            }
            for (Patient p : patients) {
                JSONObject obj = new JSONObject();
                obj.put("id", p.getId());
                obj.put("role", ROLE_PATIENT);
                obj.put("fullName", p.getFullName());
                obj.put("email", p.getEmail());
                obj.put("phone", p.getPhone());
                obj.put("password", p.getPassword());
                obj.put("reminder24Hours", p.isReminder24Hours());
                obj.put("reminder1Hour", p.isReminder1Hour());
                obj.put("followUpNotifications", p.isFollowUpNotifications());
                array.put(obj);
            }
        } catch (JSONException ignored) {
        }
        storagePrefs.edit().putString(KEY_USERS, array.toString()).apply();
    }

    private void loadAppointments() {
        appointments.clear();
        String raw = storagePrefs.getString(KEY_APPOINTMENTS, null);
        if (raw == null) {
            return;
        }
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                int id = obj.optInt("id", nextAppointmentId++);
                if (id >= nextAppointmentId) {
                    nextAppointmentId = id + 1;
                }
                DoctorClinic doctor = getDoctorById(obj.optInt("doctorId", 1));
                if (doctor == null && !doctors.isEmpty()) {
                    doctor = doctors.get(0);
                }
                Appointment.Status status;
                try {
                    status = Appointment.Status.valueOf(obj.optString("status", "UPCOMING"));
                } catch (IllegalArgumentException e) {
                    status = Appointment.Status.UPCOMING;
                }
                Appointment appt = new Appointment(
                        id,
                        doctor,
                        obj.optLong("dateMillis", DateUtils.todayMidnight()),
                        obj.optString("time", "09:00 AM"),
                        obj.optString("reason", ""),
                        status,
                        obj.optString("patientId", ""),
                        obj.optString("patientName", "")
                );
                appt.setCheckedIn(obj.optBoolean("checkedIn", false));
                appt.setClinicNotes(obj.optString("clinicNotes", ""));
                appt.setBookedAtMillis(obj.optLong("bookedAtMillis", appt.getDateMillis()));
                appt.setCheckedInAtMillis(obj.optLong("checkedInAtMillis", 0L));
                appt.setCompletedAtMillis(obj.optLong("completedAtMillis", 0L));
                appt.setPendingReschedule(obj.optBoolean("pendingReschedule", false));
                appt.setRequestedDateMillis(obj.optLong("requestedDateMillis", 0L));
                appt.setRequestedTime(obj.optString("requestedTime", ""));
                appt.setDiagnosis(obj.optString("diagnosis", ""));
                appt.setPrescription(obj.optString("prescription", ""));
                appt.setConsultationFee(obj.optDouble("consultationFee", 0.0));
                appt.setMedicationFee(obj.optDouble("medicationFee", 0.0));
                appt.setPaymentMethod(obj.optString("paymentMethod", "Cash"));
                appt.setReceiptNumber(obj.optString("receiptNumber", ""));
                appointments.add(appt);
            }
            sortAppointments();
        } catch (JSONException ignored) {
        }
    }

    private void saveAppointments() {
        JSONArray array = new JSONArray();
        try {
            for (Appointment appt : appointments) {
                JSONObject obj = new JSONObject();
                obj.put("id", appt.getId());
                obj.put("doctorId", appt.getDoctor().getId());
                obj.put("dateMillis", appt.getDateMillis());
                obj.put("time", appt.getTime());
                obj.put("reason", appt.getReason());
                obj.put("status", appt.getStatus().name());
                obj.put("patientId", appt.getPatientId());
                obj.put("patientName", appt.getPatientName());
                obj.put("checkedIn", appt.isCheckedIn());
                obj.put("clinicNotes", appt.getClinicNotes());
                obj.put("bookedAtMillis", appt.getBookedAtMillis());
                obj.put("checkedInAtMillis", appt.getCheckedInAtMillis());
                obj.put("completedAtMillis", appt.getCompletedAtMillis());
                obj.put("pendingReschedule", appt.isPendingReschedule());
                obj.put("requestedDateMillis", appt.getRequestedDateMillis());
                obj.put("requestedTime", appt.getRequestedTime());
                obj.put("diagnosis", appt.getDiagnosis());
                obj.put("prescription", appt.getPrescription());
                obj.put("consultationFee", appt.getConsultationFee());
                obj.put("medicationFee", appt.getMedicationFee());
                obj.put("paymentMethod", appt.getPaymentMethod());
                obj.put("receiptNumber", appt.getReceiptNumber());
                array.put(obj);
            }
        } catch (JSONException ignored) {
        }
        storagePrefs.edit().putString(KEY_APPOINTMENTS, array.toString()).apply();
    }

    private void loadFollowUps() {
        followUps.clear();
        String raw = storagePrefs.getString(KEY_FOLLOW_UPS, null);
        if (raw == null) {
            return;
        }
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                int id = obj.optInt("id", nextFollowUpId++);
                if (id >= nextFollowUpId) {
                    nextFollowUpId = id + 1;
                }
                FollowUpItem item = new FollowUpItem(
                        id,
                        obj.optString("patientId", ""),
                        obj.optString("clinicName", ""),
                        obj.optString("doctorName", ""),
                        obj.optString("specialty", ""),
                        obj.optLong("recommendedDateMillis", DateUtils.todayMidnight()),
                        obj.optString("reason", "")
                );
                item.setBooked(obj.optBoolean("booked", false));
                followUps.add(item);
            }
        } catch (JSONException ignored) {
        }
    }

    private void saveFollowUps() {
        JSONArray array = new JSONArray();
        try {
            for (FollowUpItem item : followUps) {
                JSONObject obj = new JSONObject();
                obj.put("id", item.getId());
                obj.put("patientId", item.getPatientId());
                obj.put("clinicName", item.getClinicName());
                obj.put("doctorName", item.getDoctorName());
                obj.put("specialty", item.getSpecialty());
                obj.put("recommendedDateMillis", item.getRecommendedDateMillis());
                obj.put("reason", item.getReason());
                obj.put("booked", item.isBooked());
                array.put(obj);
            }
        } catch (JSONException ignored) {
        }
        storagePrefs.edit().putString(KEY_FOLLOW_UPS, array.toString()).apply();
    }

    private void loadBlockedSlots() {
        blockedSlotsByDate.clear();
        String raw = storagePrefs.getString(KEY_BLOCKED_SLOTS, null);
        if (raw == null) {
            return;
        }
        try {
            JSONObject root = new JSONObject(raw);
            Iterator<String> keys = root.keys();
            while (keys.hasNext()) {
                String dateKey = keys.next();
                JSONArray slots = root.optJSONArray(dateKey);
                if (slots != null) {
                    Set<String> set = new HashSet<>();
                    for (int i = 0; i < slots.length(); i++) {
                        set.add(slots.optString(i));
                    }
                    blockedSlotsByDate.put(dateKey, set);
                }
            }
        } catch (JSONException ignored) {
        }
    }

    private void saveBlockedSlots() {
        JSONObject root = new JSONObject();
        try {
            for (Map.Entry<String, Set<String>> entry : blockedSlotsByDate.entrySet()) {
                if (!entry.getValue().isEmpty()) {
                    JSONArray arr = new JSONArray();
                    for (String slot : entry.getValue()) {
                        arr.put(slot);
                    }
                    root.put(entry.getKey(), arr);
                }
            }
        } catch (JSONException ignored) {
        }
        storagePrefs.edit().putString(KEY_BLOCKED_SLOTS, root.toString()).apply();
    }

    private void loadCustomSlots() {
        customSlotsByDate.clear();
        String raw = storagePrefs.getString(KEY_CUSTOM_SLOTS, null);
        if (raw == null) {
            return;
        }
        try {
            JSONObject root = new JSONObject(raw);
            Iterator<String> keys = root.keys();
            while (keys.hasNext()) {
                String dateKey = keys.next();
                JSONArray slots = root.optJSONArray(dateKey);
                if (slots != null) {
                    List<String> list = new ArrayList<>();
                    for (int i = 0; i < slots.length(); i++) {
                        String val = slots.optString(i);
                        if (!val.isEmpty() && !list.contains(val)) {
                            list.add(val);
                        }
                    }
                    customSlotsByDate.put(dateKey, list);
                }
            }
        } catch (JSONException ignored) {
        }
    }

    private void saveCustomSlots() {
        JSONObject root = new JSONObject();
        try {
            for (Map.Entry<String, List<String>> entry : customSlotsByDate.entrySet()) {
                if (!entry.getValue().isEmpty()) {
                    JSONArray arr = new JSONArray();
                    for (String slot : entry.getValue()) {
                        arr.put(slot);
                    }
                    root.put(entry.getKey(), arr);
                }
            }
        } catch (JSONException ignored) {
        }
        storagePrefs.edit().putString(KEY_CUSTOM_SLOTS, root.toString()).apply();
    }

    // ==================== Session & Auth ====================

    private void restoreSession() {
        String role = sessionPrefs.getString(KEY_SESSION_ROLE, null);
        String userId = sessionPrefs.getString(KEY_SESSION_USER_ID, null);
        if (ROLE_PATIENT.equals(role) && userId != null) {
            currentPatient = findPatientById(userId);
            if (currentPatient == null) {
                signOut();
            }
        }
    }

    public String getActiveSessionRole() {
        String role = sessionPrefs.getString(KEY_SESSION_ROLE, null);
        if (ROLE_PATIENT.equals(role) && currentPatient == null) {
            return null;
        }
        return role;
    }

    /**
     * Authenticates against users_json and returns ROLE_PATIENT, ROLE_CLINIC, or null.
     */
    public String authenticate(String email, String password) {
        if (email == null || password == null) {
            return null;
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.getDefault());

        if (currentClinicStaff != null
                && currentClinicStaff.getEmail().toLowerCase(Locale.getDefault()).equals(normalizedEmail)
                && clinicPassword.equals(password)) {
            currentPatient = null;
            sessionPrefs.edit()
                    .putString(KEY_SESSION_USER_ID, currentClinicStaff.getId())
                    .putString(KEY_SESSION_ROLE, ROLE_CLINIC)
                    .apply();
            return ROLE_CLINIC;
        }

        for (Patient patient : patients) {
            if (patient.getEmail().toLowerCase(Locale.getDefault()).equals(normalizedEmail)
                    && patient.getPassword().equals(password)) {
                currentPatient = patient;
                sessionPrefs.edit()
                        .putString(KEY_SESSION_USER_ID, patient.getId())
                        .putString(KEY_SESSION_ROLE, ROLE_PATIENT)
                        .apply();
                return ROLE_PATIENT;
            }
        }
        return null;
    }

    public boolean isEmailRegistered(String email) {
        String needle = email.trim().toLowerCase(Locale.getDefault());
        if (currentClinicStaff != null
                && currentClinicStaff.getEmail().toLowerCase(Locale.getDefault()).equals(needle)) {
            return true;
        }
        for (Patient patient : patients) {
            if (patient.getEmail().toLowerCase(Locale.getDefault()).equals(needle)) {
                return true;
            }
        }
        return false;
    }

    public boolean registerPatient(String fullName, String email, String phone, String password) {
        if (isEmailRegistered(email)) {
            return false;
        }
        String id = "PH-" + nextPatientSeq++;
        Patient newPatient = new Patient(id, fullName.trim(), email.trim(), phone.trim(), password);
        patients.add(newPatient);
        currentPatient = newPatient;
        saveUsers();
        sessionPrefs.edit()
                .putString(KEY_SESSION_USER_ID, newPatient.getId())
                .putString(KEY_SESSION_ROLE, ROLE_PATIENT)
                .apply();
        return true;
    }

    public boolean updateCurrentPatient(String fullName, String email, String phone) {
        Patient patient = getCurrentPatient();
        String normalizedNew = email.trim().toLowerCase(Locale.getDefault());
        String normalizedCurrent = patient.getEmail().trim().toLowerCase(Locale.getDefault());
        if (!normalizedNew.equals(normalizedCurrent) && isEmailRegistered(email)) {
            return false;
        }
        patient.setFullName(fullName.trim());
        patient.setEmail(email.trim());
        patient.setPhone(phone.trim());
        saveUsers();
        return true;
    }

    public void signOut() {
        currentPatient = null;
        sessionPrefs.edit().clear().apply();
    }

    public Patient getCurrentPatient() {
        if (currentPatient != null) {
            return currentPatient;
        }
        if (!patients.isEmpty()) {
            return patients.get(0);
        }
        return new Patient("PH-00000", "Patient", "", "");
    }

    public Patient getPatientById(String id) {
        return findPatientById(id);
    }

    public List<FollowUpItem> getFollowUpsForPatient(String patientId) {
        List<FollowUpItem> result = new ArrayList<>();
        if (patientId == null) {
            return result;
        }
        for (FollowUpItem item : followUps) {
            if (patientId.equals(item.getPatientId())) {
                result.add(item);
            }
        }
        return result;
    }

    private Patient findPatientById(String id) {
        for (Patient p : patients) {
            if (p.getId().equals(id)) {
                return p;
            }
        }
        return null;
    }

    // ==================== Catalog ====================

    public List<DoctorClinic> getDoctors() {
        return new ArrayList<>(doctors);
    }

    public List<DoctorClinic> getDistinctClinics() {
        List<DoctorClinic> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (DoctorClinic doc : doctors) {
            if (seen.add(doc.getClinicName())) {
                result.add(doc);
            }
        }
        return result;
    }

    public List<DoctorClinic> getDoctorsByClinic(String clinicName) {
        List<DoctorClinic> matches = new ArrayList<>();
        for (DoctorClinic doc : doctors) {
            if (doc.getClinicName().equalsIgnoreCase(clinicName)) {
                matches.add(doc);
            }
        }
        return matches;
    }

    public boolean hasAnyAvailableSlot(long dateMillis) {
        if (isDateUnavailable(dateMillis)) {
            return false;
        }
        for (String slot : getAllTimeSlotsForDate(dateMillis)) {
            if (!isSlotBlocked(dateMillis, slot)) {
                return true;
            }
        }
        return false;
    }

    public int getActiveAppointmentCountForCurrentPatient() {
        String activeId = getCurrentPatient().getId();
        int count = 0;
        for (Appointment appt : appointments) {
            if (activeId.equals(appt.getPatientId())
                    && appt.getStatus() == Appointment.Status.UPCOMING) {
                count++;
            }
        }
        return count;
    }

    public boolean isDoctorCurrentlyBusy(int doctorId) {
        for (Appointment appt : appointments) {
            if (appt.getStatus() == Appointment.Status.UPCOMING
                    && appt.isCheckedIn()
                    && appt.getDoctor() != null
                    && appt.getDoctor().getId() == doctorId) {
                return true;
            }
        }
        return false;
    }

    public boolean isSlotAlreadyBooked(long dateMillis, String slot, int doctorId, int excludeAppointmentId) {
        if (slot == null || slot.isEmpty()) {
            return false;
        }
        String activePatientId = getCurrentPatient().getId();
        for (Appointment appt : appointments) {
            if (appt.getId() == excludeAppointmentId) {
                continue;
            }
            if (appt.getStatus() != Appointment.Status.UPCOMING) {
                continue;
            }
            if (DateUtils.isSameDay(appt.getDateMillis(), dateMillis)
                    && slot.equalsIgnoreCase(appt.getTime())) {
                boolean sameDoctor = doctorId != -1
                        && appt.getDoctor() != null
                        && appt.getDoctor().getId() == doctorId;
                boolean samePatient = activePatientId.equals(appt.getPatientId());
                if (sameDoctor || samePatient || doctorId == -1) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean isSlotUnavailableForBooking(long dateMillis, String slot,
                                               int doctorId, int excludeAppointmentId) {
        return isDateUnavailable(dateMillis)
                || isSlotBlocked(dateMillis, slot)
                || isSlotAlreadyBooked(dateMillis, slot, doctorId, excludeAppointmentId);
    }

    public boolean hasAnyAvailableSlotForBooking(long dateMillis, int doctorId, int excludeAppointmentId) {
        if (isDateUnavailable(dateMillis)) {
            return false;
        }
        for (String slot : getAllTimeSlotsForDate(dateMillis)) {
            if (!isSlotUnavailableForBooking(dateMillis, slot, doctorId, excludeAppointmentId)) {
                return true;
            }
        }
        return false;
    }

    public List<DoctorClinic> searchDoctors(String query) {
        if (query == null || query.trim().isEmpty()) {
            return getDoctors();
        }
        String needle = query.trim().toLowerCase(Locale.getDefault());
        List<DoctorClinic> matches = new ArrayList<>();
        for (DoctorClinic doctor : doctors) {
            if (doctor.getDoctorName().toLowerCase(Locale.getDefault()).contains(needle)
                    || doctor.getClinicName().toLowerCase(Locale.getDefault()).contains(needle)
                    || doctor.getSpecialty().toLowerCase(Locale.getDefault()).contains(needle)
                    || doctor.getLocation().toLowerCase(Locale.getDefault()).contains(needle)) {
                matches.add(doctor);
            }
        }
        return matches;
    }

    public DoctorClinic getDoctorById(int doctorId) {
        for (DoctorClinic doctor : doctors) {
            if (doctor.getId() == doctorId) {
                return doctor;
            }
        }
        return null;
    }

    public List<String> getTimeSlots() {
        return new ArrayList<>(timeSlots);
    }

    // ==================== Patient Appointments & Journey ====================

    private void sortAppointments() {
        Collections.sort(appointments, new Comparator<Appointment>() {
            @Override
            public int compare(Appointment first, Appointment second) {
                boolean firstUpcoming = first.getStatus() == Appointment.Status.UPCOMING;
                boolean secondUpcoming = second.getStatus() == Appointment.Status.UPCOMING;
                if (firstUpcoming != secondUpcoming) {
                    return firstUpcoming ? -1 : 1;
                }
                if (firstUpcoming) {
                    return Long.compare(first.getDateMillis(), second.getDateMillis());
                }
                return Long.compare(second.getDateMillis(), first.getDateMillis());
            }
        });
    }

    public List<Appointment> getAppointments() {
        String activeId = getCurrentPatient().getId();
        List<Appointment> mine = new ArrayList<>();
        for (Appointment appointment : appointments) {
            if (activeId.equals(appointment.getPatientId())) {
                mine.add(appointment);
            }
        }
        return mine;
    }

    public Appointment getUpcomingAppointment() {
        Appointment next = null;
        for (Appointment appointment : getAppointments()) {
            if (appointment.getStatus() == Appointment.Status.UPCOMING
                    && (next == null || appointment.getDateMillis() < next.getDateMillis())) {
                next = appointment;
            }
        }
        return next;
    }

    public List<Appointment> getAppointmentsByStatus(Appointment.Status status) {
        List<Appointment> filtered = new ArrayList<>();
        for (Appointment appointment : getAppointments()) {
            if (appointment.getStatus() == status) {
                filtered.add(appointment);
            }
        }
        return filtered;
    }

    public List<Appointment> getCompletedAppointments() {
        List<Appointment> completed = getAppointmentsByStatus(Appointment.Status.COMPLETED);
        Collections.sort(completed, new Comparator<Appointment>() {
            @Override
            public int compare(Appointment first, Appointment second) {
                return Long.compare(second.getDateMillis(), first.getDateMillis());
            }
        });
        return completed;
    }

    public Appointment getAppointmentById(int appointmentId) {
        for (Appointment appointment : appointments) {
            if (appointment.getId() == appointmentId) {
                return appointment;
            }
        }
        return null;
    }

    public boolean hasAppointmentOnDate(long dateMillis) {
        for (Appointment appointment : getAppointments()) {
            if (appointment.getStatus() != Appointment.Status.CANCELLED
                    && DateUtils.isSameDay(appointment.getDateMillis(), dateMillis)) {
                return true;
            }
        }
        return false;
    }

    public Appointment createAppointment(DoctorClinic doctor, long dateMillis,
                                         String time, String reason) {
        Patient patient = getCurrentPatient();
        Appointment appointment = new Appointment(nextAppointmentId++, doctor, dateMillis,
                time, reason, Appointment.Status.UPCOMING,
                patient.getId(), patient.getFullName());
        appointments.add(appointment);
        sortAppointments();
        saveAppointments();
        return appointment;
    }

    public Appointment updateAppointment(int appointmentId, DoctorClinic doctor,
                                         long dateMillis, String time, String reason) {
        Appointment appointment = getAppointmentById(appointmentId);
        if (appointment == null) {
            return null;
        }
        appointment.setDoctor(doctor);
        appointment.setDateMillis(dateMillis);
        appointment.setTime(time);
        appointment.setReason(reason);
        appointment.setStatus(Appointment.Status.UPCOMING);
        sortAppointments();
        saveAppointments();
        return appointment;
    }

    public Appointment requestReschedule(int appointmentId, long newDateMillis, String newTime) {
        Appointment appointment = getAppointmentById(appointmentId);
        if (appointment == null) {
            return null;
        }
        appointment.setPendingReschedule(true);
        appointment.setRequestedDateMillis(newDateMillis);
        appointment.setRequestedTime(newTime);
        saveAppointments();
        return appointment;
    }

    public Appointment approveReschedule(int appointmentId) {
        Appointment appointment = getAppointmentById(appointmentId);
        if (appointment == null || !appointment.isPendingReschedule()) {
            return null;
        }
        appointment.setDateMillis(appointment.getRequestedDateMillis());
        appointment.setTime(appointment.getRequestedTime());
        appointment.setPendingReschedule(false);
        appointment.setRequestedDateMillis(0L);
        appointment.setRequestedTime("");
        appointment.setStatus(Appointment.Status.UPCOMING);
        sortAppointments();
        saveAppointments();
        return appointment;
    }

    public Appointment declineReschedule(int appointmentId) {
        Appointment appointment = getAppointmentById(appointmentId);
        if (appointment == null || !appointment.isPendingReschedule()) {
            return null;
        }
        appointment.setPendingReschedule(false);
        appointment.setRequestedDateMillis(0L);
        appointment.setRequestedTime("");
        saveAppointments();
        return appointment;
    }

    public void cancelAppointment(int appointmentId) {
        Appointment appointment = getAppointmentById(appointmentId);
        if (appointment != null) {
            appointment.setStatus(Appointment.Status.CANCELLED);
            appointment.setCheckedIn(false);
            sortAppointments();
            saveAppointments();
        }
    }

    public List<FollowUpItem> getFollowUps() {
        String activeId = getCurrentPatient().getId();
        List<FollowUpItem> mine = new ArrayList<>();
        for (FollowUpItem item : followUps) {
            if (item.getPatientId().isEmpty() || activeId.equals(item.getPatientId())) {
                mine.add(item);
            }
        }
        return mine;
    }

    public FollowUpItem getFollowUpById(int followUpId) {
        for (FollowUpItem item : followUps) {
            if (item.getId() == followUpId) {
                return item;
            }
        }
        return null;
    }

    public void markFollowUpBooked(int followUpId) {
        FollowUpItem item = getFollowUpById(followUpId);
        if (item != null) {
            item.setBooked(true);
            saveFollowUps();
        }
    }

    public int getStreakCount() {
        return getCompletedAppointments().size();
    }

    public int getCarePlanCompleted() {
        return getCompletedAppointments().size();
    }

    public int getCarePlanTotal() {
        return getCarePlanCompleted() + getFollowUps().size();
    }

    public List<ReminderAlert> getReminderAlerts() {
        List<ReminderAlert> alerts = new ArrayList<>();
        Appointment next = getUpcomingAppointment();
        if (next != null) {
            alerts.add(new ReminderAlert("Upcoming appointment",
                    next.getDoctor().getDoctorName() + " · "
                            + next.getFormattedDate() + " at " + next.getTime()));
        }
        List<FollowUpItem> myFollowUps = getFollowUps();
        for (FollowUpItem item : myFollowUps) {
            if (!item.isBooked()) {
                alerts.add(new ReminderAlert("Follow-up recommended",
                        item.getClinicName() + " · book by " + item.getFormattedDate()));
                break;
            }
        }
        int completed = getCompletedAppointments().size();
        if (completed > 0) {
            alerts.add(new ReminderAlert("Care plan update",
                    completed + " visit(s) completed on schedule"));
        }
        return alerts;
    }

    public static class ReminderAlert {
        private final String title;
        private final String detail;

        public ReminderAlert(String title, String detail) {
            this.title = title;
            this.detail = detail;
        }

        public String getTitle() {
            return title;
        }

        public String getDetail() {
            return detail;
        }
    }

    // ==================== Clinic Portal Operations ====================

    public ClinicStaff getCurrentClinicStaff() {
        return currentClinicStaff;
    }

    public List<Appointment> getClinicAppointments() {
        return new ArrayList<>(appointments);
    }

    public List<Appointment> getTodayClinicAppointments() {
        long today = DateUtils.todayMidnight();
        List<Appointment> list = new ArrayList<>();
        for (Appointment appointment : appointments) {
            if (DateUtils.isSameDay(appointment.getDateMillis(), today)) {
                list.add(appointment);
            }
        }
        return list;
    }

    public boolean hasClinicAppointmentOnDate(long dateMillis) {
        for (Appointment appointment : appointments) {
            if (appointment.getStatus() != Appointment.Status.CANCELLED
                    && DateUtils.isSameDay(appointment.getDateMillis(), dateMillis)) {
                return true;
            }
        }
        return false;
    }

    public void checkInAppointment(int appointmentId) {
        Appointment appointment = getAppointmentById(appointmentId);
        if (appointment != null && appointment.getStatus() == Appointment.Status.UPCOMING) {
            appointment.setCheckedIn(true);
            appointment.setCheckedInAtMillis(System.currentTimeMillis());
            saveAppointments();
        }
    }

    public void completeAppointment(int appointmentId, String clinicNotes) {
        completeAppointment(appointmentId, "", "", clinicNotes, 0.0, 0.0, "Cash");
    }

    public Appointment completeAppointment(int appointmentId, String diagnosis,
                                           String prescription, String clinicNotes,
                                           double consultationFee, double medicationFee,
                                           String paymentMethod) {
        Appointment appointment = getAppointmentById(appointmentId);
        if (appointment == null) {
            return null;
        }
        appointment.setCheckedIn(false);
        appointment.setPendingReschedule(false);
        appointment.setDiagnosis(diagnosis);
        appointment.setPrescription(prescription);
        appointment.setClinicNotes(clinicNotes);
        appointment.setConsultationFee(consultationFee);
        appointment.setMedicationFee(medicationFee);
        appointment.setPaymentMethod(paymentMethod);
        appointment.setCompletedAtMillis(System.currentTimeMillis());
        if (appointment.getReceiptNumber().isEmpty()) {
            appointment.setReceiptNumber(
                    String.format(Locale.US, "RCP-%04d", appointment.getId()));
        }
        appointment.setStatus(Appointment.Status.COMPLETED);
        sortAppointments();
        saveAppointments();
        return appointment;
    }

    public FollowUpItem addFollowUp(String patientId, String clinicName, String doctorName,
                                    String specialty, long recommendedDateMillis, String reason) {
        FollowUpItem item = new FollowUpItem(
                nextFollowUpId++, patientId, clinicName, doctorName, specialty,
                recommendedDateMillis, reason);
        followUps.add(0, item);
        saveFollowUps();
        return item;
    }

    public List<Patient> getClinicPatients() {
        return new ArrayList<>(patients);
    }

    /**
     * Adds a patient scanned from a Digital Health Card QR into the clinic's patient directory.
     * Returns true if newly added, false if already present.
     */
    public boolean importPatientFromQr(Patient scanned) {
        if (scanned == null || scanned.getId().isEmpty()) {
            return false;
        }
        for (Patient existing : patients) {
            if (existing.getId().equalsIgnoreCase(scanned.getId())
                    || (!scanned.getEmail().isEmpty()
                    && existing.getEmail().equalsIgnoreCase(scanned.getEmail()))) {
                return false;
            }
        }
        patients.add(0, scanned);
        saveUsers();
        return true;
    }

    public List<Patient> searchClinicPatients(String query) {
        if (query == null || query.trim().isEmpty()) {
            return getClinicPatients();
        }
        String needle = query.trim().toLowerCase(Locale.getDefault());
        List<Patient> matches = new ArrayList<>();
        for (Patient patient : patients) {
            if (patient.getFullName().toLowerCase(Locale.getDefault()).contains(needle)
                    || patient.getId().toLowerCase(Locale.getDefault()).contains(needle)
                    || patient.getEmail().toLowerCase(Locale.getDefault()).contains(needle)) {
                matches.add(patient);
            }
        }
        return matches;
    }

    public List<Appointment> getAppointmentsForPatient(String patientId) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment appointment : appointments) {
            if (patientId.equals(appointment.getPatientId())) {
                result.add(appointment);
            }
        }
        return result;
    }

    private String dateKey(long dateMillis) {
        return DateUtils.formatFullDate(dateMillis);
    }

    public boolean isSlotBlocked(long dateMillis, String slot) {
        Set<String> blocked = blockedSlotsByDate.get(dateKey(dateMillis));
        return blocked != null && blocked.contains(slot);
    }

    public void toggleSlotBlocked(long dateMillis, String slot) {
        String key = dateKey(dateMillis);
        Set<String> blocked = blockedSlotsByDate.get(key);
        if (blocked == null) {
            blocked = new HashSet<>();
            blockedSlotsByDate.put(key, blocked);
        }
        if (blocked.contains(slot)) {
            blocked.remove(slot);
        } else {
            blocked.add(slot);
        }
        saveBlockedSlots();
    }

    public void setSlotBlocked(long dateMillis, String slot, boolean isBlocked) {
        String key = dateKey(dateMillis);
        Set<String> blocked = blockedSlotsByDate.get(key);
        if (blocked == null) {
            blocked = new HashSet<>();
            blockedSlotsByDate.put(key, blocked);
        }
        if (isBlocked) {
            blocked.add(slot);
        } else {
            blocked.remove(slot);
        }
        saveBlockedSlots();
    }

    public List<String> getAllTimeSlotsForDate(long dateMillis) {
        List<String> combined = new ArrayList<>(timeSlots);
        List<String> custom = customSlotsByDate.get(dateKey(dateMillis));
        if (custom != null) {
            for (String slot : custom) {
                if (!combined.contains(slot)) {
                    combined.add(slot);
                }
            }
        }
        return combined;
    }

    public void addCustomSlot(long dateMillis, String slot) {
        if (slot == null || slot.trim().isEmpty()) {
            return;
        }
        String formatted = slot.trim();
        String key = dateKey(dateMillis);
        if (!timeSlots.contains(formatted)) {
            List<String> custom = customSlotsByDate.get(key);
            if (custom == null) {
                custom = new ArrayList<>();
                customSlotsByDate.put(key, custom);
            }
            if (!custom.contains(formatted)) {
                custom.add(formatted);
                saveCustomSlots();
            }
        }
        setSlotBlocked(dateMillis, formatted, false);
    }

    // ==================== Doctors, Unavailable Dates, Documents & Heatmap ====================

    private void loadDoctors() {
        doctors.clear();
        String raw = storagePrefs.getString(KEY_DOCTORS, null);
        if (raw == null) {
            seedDefaultDoctors();
            return;
        }
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                int id = obj.optInt("id", nextDoctorId++);
                if (id >= nextDoctorId) {
                    nextDoctorId = id + 1;
                }
                doctors.add(new DoctorClinic(
                        id,
                        obj.optString("doctorName", ""),
                        obj.optString("specialty", "General Medicine"),
                        obj.optString("clinicName", ""),
                        obj.optString("location", ""),
                        obj.optInt("avatarColor", 0xFFA3FAEF),
                        obj.optDouble("serviceFee", 500.0)
                ));
            }
        } catch (JSONException ignored) {
        }
        if (doctors.isEmpty()) {
            seedDefaultDoctors();
        }
    }

    private void saveDoctors() {
        JSONArray array = new JSONArray();
        try {
            for (DoctorClinic d : doctors) {
                JSONObject obj = new JSONObject();
                obj.put("id", d.getId());
                obj.put("doctorName", d.getDoctorName());
                obj.put("specialty", d.getSpecialty());
                obj.put("clinicName", d.getClinicName());
                obj.put("location", d.getLocation());
                obj.put("avatarColor", d.getAvatarColor());
                obj.put("serviceFee", d.getServiceFee());
                array.put(obj);
            }
        } catch (JSONException ignored) {
        }
        storagePrefs.edit().putString(KEY_DOCTORS, array.toString()).apply();
    }

    public DoctorClinic addClinicDoctor(String doctorName, String specialty, double serviceFee) {
        String name = doctorName.trim();
        if (!name.toLowerCase(Locale.getDefault()).startsWith("dr.")) {
            name = "Dr. " + name;
        }
        int[] palette = {0xFFA3FAEF, 0xFFFFE6CC, 0xFFDEE8FF, 0xFF9CF2E8};
        int color = palette[doctors.size() % palette.length];
        DoctorClinic added = new DoctorClinic(
                nextDoctorId++,
                name,
                specialty.trim(),
                currentClinicStaff.getClinicName(),
                currentClinicStaff.getLocation(),
                color,
                serviceFee
        );
        doctors.add(0, added);
        saveDoctors();
        return added;
    }

    public DoctorClinic updateClinicDoctor(int doctorId, String doctorName,
                                           String specialty, double serviceFee) {
        String name = doctorName.trim();
        if (!name.toLowerCase(Locale.getDefault()).startsWith("dr.")) {
            name = "Dr. " + name;
        }
        for (int i = 0; i < doctors.size(); i++) {
            DoctorClinic existing = doctors.get(i);
            if (existing.getId() == doctorId) {
                DoctorClinic updated = new DoctorClinic(
                        existing.getId(),
                        name,
                        specialty.trim(),
                        existing.getClinicName(),
                        existing.getLocation(),
                        existing.getAvatarColor(),
                        serviceFee
                );
                doctors.set(i, updated);
                saveDoctors();
                return updated;
            }
        }
        return null;
    }

    public boolean removeClinicDoctor(int doctorId) {
        for (int i = 0; i < doctors.size(); i++) {
            if (doctors.get(i).getId() == doctorId) {
                doctors.remove(i);
                saveDoctors();
                return true;
            }
        }
        return false;
    }

    public void updateClinicProfile(String clinicName, String doctorName, String occupation,
                                    String location, double defaultServiceFee) {
        currentClinicStaff.setClinicName(clinicName.trim());
        currentClinicStaff.setName(doctorName.trim());
        currentClinicStaff.setRole(occupation.trim());
        currentClinicStaff.setLocation(location.trim());
        currentClinicStaff.setDefaultServiceFee(defaultServiceFee);
        saveUsers();

        // Sync lead doctor entry in catalog so patients see updated clinic info & fee
        for (int i = 0; i < doctors.size(); i++) {
            DoctorClinic d = doctors.get(i);
            if (d.getId() == currentClinicStaff.getDoctorId()) {
                doctors.set(i, new DoctorClinic(
                        d.getId(),
                        doctorName.trim(),
                        occupation.trim(),
                        clinicName.trim(),
                        location.trim(),
                        d.getAvatarColor(),
                        defaultServiceFee
                ));
                saveDoctors();
                break;
            }
        }
    }

    private void loadUnavailableDates() {
        unavailableDates.clear();
        String raw = storagePrefs.getString(KEY_UNAVAILABLE_DATES, null);
        if (raw == null) {
            return;
        }
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                unavailableDates.add(array.optString(i));
            }
        } catch (JSONException ignored) {
        }
    }

    private void saveUnavailableDates() {
        JSONArray array = new JSONArray();
        for (String key : unavailableDates) {
            array.put(key);
        }
        storagePrefs.edit().putString(KEY_UNAVAILABLE_DATES, array.toString()).apply();
    }

    public boolean isDateUnavailable(long dateMillis) {
        return unavailableDates.contains(dateKey(dateMillis));
    }

    public void setDateUnavailable(long dateMillis, boolean unavailable) {
        String key = dateKey(dateMillis);
        if (unavailable) {
            unavailableDates.add(key);
        } else {
            unavailableDates.remove(key);
        }
        saveUnavailableDates();
    }

    private void loadDocuments() {
        patientDocuments.clear();
        String raw = storagePrefs.getString(KEY_DOCUMENTS, null);
        if (raw == null) {
            return;
        }
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                int id = obj.optInt("id", nextDocumentId++);
                if (id >= nextDocumentId) {
                    nextDocumentId = id + 1;
                }
                patientDocuments.add(new PatientDocument(
                        id,
                        obj.optString("patientId", ""),
                        obj.optString("title", ""),
                        obj.optString("category", "General"),
                        obj.optString("notes", ""),
                        obj.optString("fileName", ""),
                        obj.optLong("addedAtMillis", System.currentTimeMillis())
                ));
            }
        } catch (JSONException ignored) {
        }
    }

    private void saveDocuments() {
        JSONArray array = new JSONArray();
        try {
            for (PatientDocument doc : patientDocuments) {
                JSONObject obj = new JSONObject();
                obj.put("id", doc.getId());
                obj.put("patientId", doc.getPatientId());
                obj.put("title", doc.getTitle());
                obj.put("category", doc.getCategory());
                obj.put("notes", doc.getNotes());
                obj.put("fileName", doc.getFileName());
                obj.put("addedAtMillis", doc.getAddedAtMillis());
                array.put(obj);
            }
        } catch (JSONException ignored) {
        }
        storagePrefs.edit().putString(KEY_DOCUMENTS, array.toString()).apply();
    }

    public PatientDocument addPatientDocument(String patientId, String title, String category,
                                              String notes, String fileName) {
        PatientDocument doc = new PatientDocument(
                nextDocumentId++, patientId, title.trim(), category,
                notes.trim(), fileName == null ? "" : fileName, System.currentTimeMillis());
        patientDocuments.add(0, doc);
        saveDocuments();
        return doc;
    }

    public List<PatientDocument> getDocumentsForPatient(String patientId) {
        List<PatientDocument> result = new ArrayList<>();
        for (PatientDocument doc : patientDocuments) {
            if (patientId != null && patientId.equals(doc.getPatientId())) {
                result.add(doc);
            }
        }
        return result;
    }

    /** Counts non-cancelled clinic visits on a given date (used for the commit-style heatmap). */
    public int getClinicVisitCountOnDate(long dateMillis) {
        int count = 0;
        for (Appointment appt : appointments) {
            if (appt.getStatus() != Appointment.Status.CANCELLED
                    && DateUtils.isSameDay(appt.getDateMillis(), dateMillis)) {
                count++;
            }
        }
        return count;
    }

    public List<Appointment> getRecentClinicBookings() {
        List<Appointment> recent = new ArrayList<>();
        for (Appointment appt : appointments) {
            if (appt.getStatus() == Appointment.Status.UPCOMING) {
                recent.add(appt);
            }
        }
        return recent;
    }
}
