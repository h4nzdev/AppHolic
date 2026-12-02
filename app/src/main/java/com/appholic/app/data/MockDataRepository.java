package com.appholic.app.data;

import com.appholic.app.model.Appointment;
import com.appholic.app.model.DoctorClinic;
import com.appholic.app.model.FollowUpItem;
import com.appholic.app.model.Patient;
import com.appholic.app.util.DateUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * In-memory, frontend-only source of truth for the AppHolic mockup.
 * No database, network, or persistence is involved.
 */
public class MockDataRepository {

    private static final MockDataRepository INSTANCE = new MockDataRepository();

    private final Patient currentPatient;
    private final List<DoctorClinic> doctors = new ArrayList<>();
    private final List<Appointment> appointments = new ArrayList<>();
    private final List<FollowUpItem> followUps = new ArrayList<>();
    private final List<String> timeSlots = new ArrayList<>();
    private final int streakCount = 3;
    private int nextAppointmentId = 100;

    private MockDataRepository() {
        currentPatient = new Patient(
                "PH-20481",
                "Maya Chen",
                "maya.chen@example.com",
                "+65 9123 4567"
        );
        seedDoctors();
        seedTimeSlots();
        seedAppointments();
        seedFollowUps();
    }

    public static MockDataRepository getInstance() {
        return INSTANCE;
    }

    private void seedDoctors() {
        doctors.add(new DoctorClinic(1, "Dr. Aisha Rahman", "General Medicine",
                "Riverside Family Clinic", "Riverside · 2.4 km", 0xFFA3FAEF));
        doctors.add(new DoctorClinic(2, "Dr. Daniel Okafor", "Cardiology",
                "Northgate Medical Centre", "Northgate · 4.1 km", 0xFFFFE6CC));
        doctors.add(new DoctorClinic(3, "Dr. Sofia Alvarez", "Pediatrics",
                "Little Bloom Clinic", "Midtown · 1.8 km", 0xFFDEE8FF));
        doctors.add(new DoctorClinic(4, "Dr. Wei Lin", "Dermatology",
                "ClearSkin Clinic", "Eastside · 5.0 km", 0xFF9CF2E8));
        doctors.add(new DoctorClinic(5, "Dr. Priya Nair", "Women's Health",
                "Harbour Health Clinic", "Harbour · 3.2 km", 0xFFFFE6CC));
        doctors.add(new DoctorClinic(6, "Dr. Marcus Lee", "Orthopaedics",
                "Summit Orthopaedic Clinic", "Summit · 6.3 km", 0xFFDEE8FF));
    }

    private void seedTimeSlots() {
        Collections.addAll(timeSlots,
                "09:00 AM", "10:30 AM", "11:15 AM",
                "01:30 PM", "02:45 PM", "03:00 PM",
                "04:15 PM", "05:00 PM", "06:30 PM");
    }

    private void seedAppointments() {
        long today = DateUtils.todayMidnight();
        DoctorClinic general = doctors.get(0);
        DoctorClinic cardio = doctors.get(1);

        appointments.add(new Appointment(1, general, DateUtils.addDays(today, 2),
                "10:30 AM", "Persistent cough follow-up", Appointment.Status.UPCOMING));
        appointments.add(new Appointment(2, cardio, DateUtils.addDays(today, 5),
                "03:00 PM", "Blood pressure review", Appointment.Status.UPCOMING));
        appointments.add(new Appointment(3, general, DateUtils.addDays(today, -21),
                "09:00 AM", "Annual health check", Appointment.Status.COMPLETED));
        appointments.add(new Appointment(4, general, DateUtils.addDays(today, -42),
                "09:30 AM", "Cough and fatigue consultation", Appointment.Status.COMPLETED));
        appointments.add(new Appointment(5, general, DateUtils.addDays(today, -63),
                "10:00 AM", "Initial consultation", Appointment.Status.COMPLETED));
        appointments.add(new Appointment(6, cardio, DateUtils.addDays(today, -7),
                "01:30 PM", "Routine ECG review", Appointment.Status.CANCELLED));

        sortAppointments();
    }

    private void seedFollowUps() {
        long today = DateUtils.todayMidnight();
        followUps.add(new FollowUpItem(1, "Riverside Family Clinic", "Dr. Aisha Rahman",
                "General Medicine", DateUtils.addDays(today, 7), "3-month follow-up review"));
        followUps.add(new FollowUpItem(2, "Northgate Medical Centre", "Dr. Daniel Okafor",
                "Cardiology", DateUtils.addDays(today, 30), "Cardiology care plan check-in"));
    }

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

    public boolean signIn(String email, String password) {
        return email != null && !email.trim().isEmpty()
                && password != null && !password.trim().isEmpty();
    }

    public void registerPatient(String fullName, String email, String phone) {
        currentPatient.setFullName(fullName);
        currentPatient.setEmail(email);
        currentPatient.setPhone(phone);
    }

    public void signOut() {
        // Mockup only: profile preferences are intentionally retained.
    }

    public Patient getCurrentPatient() {
        return currentPatient;
    }

    public List<DoctorClinic> getDoctors() {
        return new ArrayList<>(doctors);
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

    public List<Appointment> getAppointments() {
        return new ArrayList<>(appointments);
    }

    public Appointment getUpcomingAppointment() {
        Appointment next = null;
        for (Appointment appointment : appointments) {
            if (appointment.getStatus() == Appointment.Status.UPCOMING
                    && (next == null || appointment.getDateMillis() < next.getDateMillis())) {
                next = appointment;
            }
        }
        return next;
    }

    public List<Appointment> getAppointmentsByStatus(Appointment.Status status) {
        List<Appointment> filtered = new ArrayList<>();
        for (Appointment appointment : appointments) {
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
        for (Appointment appointment : appointments) {
            if (appointment.getStatus() != Appointment.Status.CANCELLED
                    && DateUtils.isSameDay(appointment.getDateMillis(), dateMillis)) {
                return true;
            }
        }
        return false;
    }

    public Appointment createAppointment(DoctorClinic doctor, long dateMillis,
                                         String time, String reason) {
        Appointment appointment = new Appointment(nextAppointmentId++, doctor, dateMillis,
                time, reason, Appointment.Status.UPCOMING);
        appointments.add(appointment);
        sortAppointments();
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
        return appointment;
    }

    public void cancelAppointment(int appointmentId) {
        Appointment appointment = getAppointmentById(appointmentId);
        if (appointment != null) {
            appointment.setStatus(Appointment.Status.CANCELLED);
            sortAppointments();
        }
    }

    public List<FollowUpItem> getFollowUps() {
        return new ArrayList<>(followUps);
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
        }
    }

    public int getStreakCount() {
        return streakCount;
    }

    public int getCarePlanCompleted() {
        return getCompletedAppointments().size();
    }

    public int getCarePlanTotal() {
        return getCarePlanCompleted() + followUps.size();
    }

    public List<ReminderAlert> getReminderAlerts() {
        List<ReminderAlert> alerts = new ArrayList<>();
        Appointment next = getUpcomingAppointment();
        if (next != null) {
            alerts.add(new ReminderAlert("Upcoming appointment",
                    next.getDoctor().getDoctorName() + " · "
                            + next.getFormattedDate() + " at " + next.getTime()));
        }
        if (!followUps.isEmpty()) {
            FollowUpItem recommended = followUps.get(0);
            alerts.add(new ReminderAlert("Follow-up recommended",
                    recommended.getClinicName() + " · book by "
                            + recommended.getFormattedDate()));
        }
        alerts.add(new ReminderAlert("Care plan update",
                streakCount + " follow-ups completed on schedule"));
        return alerts;
    }

    /** Lightweight reminder row model used by the dashboard. */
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
}
