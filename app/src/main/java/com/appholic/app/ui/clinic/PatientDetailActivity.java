package com.appholic.app.ui.clinic;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityPatientDetailBinding;
import com.appholic.app.databinding.ItemPatientDocumentBinding;
import com.appholic.app.databinding.ItemPatientTimelineRowBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.FollowUpItem;
import com.appholic.app.model.Patient;
import com.appholic.app.model.PatientDocument;
import com.appholic.app.ui.appointments.ReceiptActivity;
import com.appholic.app.util.DateUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PatientDetailActivity extends AppCompatActivity {

    public static final String EXTRA_PATIENT_ID = "extra_patient_id";

    private ActivityPatientDetailBinding binding;
    private String patientId;
    private Patient patient;

    public static void start(Context context, String patientId) {
        Intent intent = new Intent(context, PatientDetailActivity.class);
        intent.putExtra(EXTRA_PATIENT_ID, patientId);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPatientDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        patientId = getIntent().getStringExtra(EXTRA_PATIENT_ID);
        if (patientId == null) {
            finish();
            return;
        }

        binding.btnTopDocs.setOnClickListener(v -> {
            if (patient != null) {
                PatientDocumentsActivity.start(this, patient.getId(), patient.getFullName(), false);
            }
        });

        binding.btnOpenDocuments.setOnClickListener(v -> {
            if (patient != null) {
                AddDocumentActivity.start(this, patient.getId(), patient.getFullName());
            }
        });

        binding.tvViewAllDocuments.setOnClickListener(v -> {
            if (patient != null) {
                PatientDocumentsActivity.start(this, patient.getId(), patient.getFullName(), false);
            }
        });

        binding.btnRecommendFollowUp.setOnClickListener(v -> {
            if (patient != null) {
                AddFollowUpActivity.start(this, patient.getId(), patient.getFullName());
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderPatientDetails();
    }

    private void renderPatientDetails() {
        MockDataRepository repo = MockDataRepository.getInstance();
        patient = repo.getPatientById(patientId);
        if (patient == null) {
            finish();
            return;
        }

        binding.tvPatientAvatar.setText(patient.getInitials());
        binding.tvPatientName.setText(patient.getFullName());
        String emailPart = patient.getEmail().isEmpty() ? "No email" : patient.getEmail();
        binding.tvPatientMeta.setText(patient.getId() + " · " + emailPart);
        binding.tvPatientPhone.setText(
                patient.getPhone().isEmpty() ? "No phone provided" : patient.getPhone());

        List<Appointment> visits = repo.getAppointmentsForPatient(patient.getId());
        List<PatientDocument> docs = repo.getDocumentsForPatient(patient.getId());
        List<FollowUpItem> followUps = repo.getFollowUpsForPatient(patient.getId());

        double lifetimeSpent = 0.0;
        long lastVisitMillis = 0L;
        for (Appointment appt : visits) {
            if (appt.getStatus() == Appointment.Status.COMPLETED) {
                lifetimeSpent += appt.getConsultationFee() + appt.getMedicationFee();
            }
            if (appt.getStatus() != Appointment.Status.CANCELLED
                    && appt.getDateMillis() > lastVisitMillis) {
                lastVisitMillis = appt.getDateMillis();
            }
        }

        binding.tvStatVisits.setText(String.valueOf(visits.size()));
        binding.tvStatTotalSpent.setText(String.format(Locale.US, "PHP %,.0f", lifetimeSpent));
        binding.tvStatLastVisit.setText(
                lastVisitMillis == 0L ? "—" : formatShortDate(lastVisitMillis));
        binding.tvViewAllDocuments.setText("Docs (" + docs.size() + ")");

        renderVisitsTimeline(visits);
        renderAmberAlert(followUps, visits);
        renderDocuments(docs);
    }

    private void renderVisitsTimeline(List<Appointment> visits) {
        binding.visitsContainer.removeAllViews();
        if (visits.isEmpty()) {
            binding.tvEmptyVisits.setVisibility(View.VISIBLE);
            binding.visitsContainer.setVisibility(View.GONE);
            return;
        }
        binding.tvEmptyVisits.setVisibility(View.GONE);
        binding.visitsContainer.setVisibility(View.VISIBLE);

        long today = DateUtils.todayMidnight();
        LayoutInflater inflater = LayoutInflater.from(this);

        for (int i = 0; i < visits.size(); i++) {
            Appointment appt = visits.get(i);
            ItemPatientTimelineRowBinding row = ItemPatientTimelineRowBinding.inflate(
                    inflater, binding.visitsContainer, false);

            // Hide top line on first item and bottom line on last item
            row.viewLineTop.setVisibility(i == 0 ? View.INVISIBLE : View.VISIBLE);
            row.viewLineBottom.setVisibility(i == visits.size() - 1 ? View.INVISIBLE : View.VISIBLE);

            boolean isToday = DateUtils.isSameDay(appt.getDateMillis(), today);
            boolean isActive = appt.getStatus() == Appointment.Status.UPCOMING;

            row.tvTimelineDate.setText(isToday ? "Today" : formatShortDate(appt.getDateMillis()));
            row.viewTimelineDot.setBackgroundResource(
                    isActive ? R.drawable.bg_timeline_dot_active : R.drawable.bg_timeline_dot_past);

            String title = appt.getReason().isEmpty() ? "General consultation" : appt.getReason();
            row.tvTimelineTitle.setText(title);

            String sub = appt.getDoctor().getDoctorName() + " · " + appt.getTime();
            if (appt.getStatus() == Appointment.Status.COMPLETED && !appt.getDiagnosis().isEmpty()) {
                sub = appt.getDiagnosis() + " · " + appt.getDoctor().getDoctorName();
            }
            row.tvTimelineSub.setText(sub);

            if (appt.getStatus() == Appointment.Status.UPCOMING) {
                row.tvTimelineRight.setText(isToday ? "Today" : "Upcoming");
                row.tvTimelineRight.setBackgroundResource(R.drawable.bg_chip_completed);
                int padH = (int) (8 * getResources().getDisplayMetrics().density);
                int padV = (int) (3 * getResources().getDisplayMetrics().density);
                row.tvTimelineRight.setPadding(padH, padV, padH, padV);
                row.tvTimelineRight.setTextColor(
                        ContextCompat.getColor(this, R.color.badge_completed_text));
            } else if (appt.getStatus() == Appointment.Status.COMPLETED) {
                double paid = appt.getConsultationFee() + appt.getMedicationFee();
                row.tvTimelineRight.setBackground(null);
                row.tvTimelineRight.setPadding(0, 0, 0, 0);
                row.tvTimelineRight.setText(String.format(Locale.US, "PHP %,.0f", paid));
                row.tvTimelineRight.setTextColor(
                        ContextCompat.getColor(this, R.color.text_primary));
                row.getRoot().setOnClickListener(v -> ReceiptActivity.start(this, appt.getId()));
            } else {
                row.tvTimelineRight.setBackground(null);
                row.tvTimelineRight.setPadding(0, 0, 0, 0);
                row.tvTimelineRight.setText("Cancelled");
                row.tvTimelineRight.setTextColor(
                        ContextCompat.getColor(this, R.color.text_secondary));
            }

            binding.visitsContainer.addView(row.getRoot());
        }
    }

    private void renderAmberAlert(List<FollowUpItem> followUps, List<Appointment> visits) {
        if (!followUps.isEmpty()) {
            FollowUpItem latest = followUps.get(0);
            String status = latest.isBooked() ? "Follow-up booked" : "Follow-up recommended";
            binding.tvAlertBannerTitle.setText(status + " · " + latest.getFormattedDate());
            binding.tvAlertBannerBody.setText(
                    latest.getReason() + " (" + latest.getDoctorName() + ")");
            binding.layoutAmberAlert.setVisibility(View.VISIBLE);
            return;
        }
        // Fallback: surface latest clinic note if present
        for (Appointment appt : visits) {
            if (!appt.getClinicNotes().isEmpty()) {
                binding.tvAlertBannerTitle.setText("Latest clinic note · " + formatShortDate(appt.getDateMillis()));
                binding.tvAlertBannerBody.setText(appt.getClinicNotes());
                binding.layoutAmberAlert.setVisibility(View.VISIBLE);
                return;
            }
        }
        binding.tvAlertBannerTitle.setText("Care notes & follow-ups");
        binding.tvAlertBannerBody.setText("No follow-ups or special alerts recorded yet. Tap Follow-up above to add one.");
        binding.layoutAmberAlert.setVisibility(View.VISIBLE);
    }

    private void renderDocuments(List<PatientDocument> docs) {
        binding.documentsContainer.removeAllViews();
        if (docs.isEmpty()) {
            binding.tvEmptyDocuments.setVisibility(View.VISIBLE);
            binding.documentsContainer.setVisibility(View.GONE);
            return;
        }
        binding.tvEmptyDocuments.setVisibility(View.GONE);
        binding.documentsContainer.setVisibility(View.VISIBLE);

        LayoutInflater inflater = LayoutInflater.from(this);
        int limit = Math.min(docs.size(), 3);
        for (int i = 0; i < limit; i++) {
            PatientDocument doc = docs.get(i);
            ItemPatientDocumentBinding row = ItemPatientDocumentBinding.inflate(
                    inflater, binding.documentsContainer, false);
            row.tvDocTitle.setText(doc.getTitle());
            row.tvDocCategory.setText(doc.getCategory());
            row.tvDocDate.setText("Added " + doc.getFormattedDate());
            if (!doc.getFileName().isEmpty()) {
                row.tvDocFile.setText("File: " + doc.getFileName());
                row.tvDocFile.setVisibility(View.VISIBLE);
            } else {
                row.tvDocFile.setVisibility(View.GONE);
            }
            if (!doc.getNotes().isEmpty()) {
                row.tvDocNotes.setText(doc.getNotes());
                row.tvDocNotes.setVisibility(View.VISIBLE);
            } else {
                row.tvDocNotes.setVisibility(View.GONE);
            }
            binding.documentsContainer.addView(row.getRoot());
        }
    }

    private static String formatShortDate(long millis) {
        return new SimpleDateFormat("d MMM", Locale.getDefault()).format(new Date(millis));
    }
}
