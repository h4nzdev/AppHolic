package com.appholic.app.ui.clinic;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityClinicNotificationsBinding;
import com.appholic.app.databinding.ItemClinicNotificationBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.util.DateUtils;
import com.appholic.app.util.NotificationHelper;
import com.appholic.app.util.ReminderScheduler;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

public class ClinicNotificationsActivity extends AppCompatActivity {

    private ActivityClinicNotificationsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityClinicNotificationsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderAlerts();
    }

    private void renderAlerts() {
        MockDataRepository repo = MockDataRepository.getInstance();
        List<Appointment> upcoming = repo.getRecentClinicBookings();

        List<Appointment> rescheduleRequests = new ArrayList<>();
        List<Appointment> regularBookings = new ArrayList<>();
        for (Appointment appt : upcoming) {
            if (appt.isPendingReschedule()) {
                rescheduleRequests.add(appt);
            } else {
                regularBookings.add(appt);
            }
        }

        String bookingWord = upcoming.size() == 1 ? "upcoming booking" : "upcoming bookings";
        String reschedWord = rescheduleRequests.size() == 1
                ? "reschedule request" : "reschedule requests";
        binding.tvClinicAlertsSubtitle.setText(
                upcoming.size() + " " + bookingWord + " · "
                        + rescheduleRequests.size() + " " + reschedWord);

        binding.rescheduleContainer.removeAllViews();
        binding.incomingContainer.removeAllViews();

        if (upcoming.isEmpty()) {
            binding.tvRescheduleHeader.setVisibility(View.GONE);
            binding.tvIncomingHeader.setVisibility(View.GONE);
            binding.emptyClinicAlertsState.setVisibility(View.VISIBLE);
            return;
        }
        binding.emptyClinicAlertsState.setVisibility(View.GONE);

        LayoutInflater inflater = LayoutInflater.from(this);

        if (rescheduleRequests.isEmpty()) {
            binding.tvRescheduleHeader.setVisibility(View.GONE);
        } else {
            binding.tvRescheduleHeader.setVisibility(View.VISIBLE);
            for (Appointment appt : rescheduleRequests) {
                ItemClinicNotificationBinding row = ItemClinicNotificationBinding.inflate(
                        inflater, binding.rescheduleContainer, false);
                row.tvAlertTitle.setText(appt.getPatientName());
                row.tvAlertBadge.setText("Reschedule");
                row.tvAlertBadge.setBackgroundResource(R.drawable.bg_chip_upcoming);
                row.tvAlertBadge.setTextColor(
                        ContextCompat.getColor(this, R.color.badge_upcoming_text));
                row.tvAlertSchedule.setText(
                        "Requested: " + DateUtils.formatFullDate(appt.getRequestedDateMillis())
                                + " at " + appt.getRequestedTime());
                row.tvAlertDetail.setText(
                        "Current: " + appt.getFormattedDate() + " at " + appt.getTime()
                                + " · " + appt.getDoctor().getDoctorName());
                row.layoutRescheduleActions.setVisibility(View.VISIBLE);

                row.btnApproveAlert.setOnClickListener(v -> {
                    Appointment updated = repo.approveReschedule(appt.getId());
                    if (updated != null) {
                        NotificationHelper.notifyRescheduleApproved(this, updated);
                        ReminderScheduler.scheduleForAppointment(this, updated, null);
                        renderAlerts();
                        Snackbar.make(binding.getRoot(),
                                getString(R.string.clinic_reschedule_approved_snackbar,
                                        updated.getPatientName()),
                                Snackbar.LENGTH_SHORT).show();
                    }
                });

                row.btnDeclineAlert.setOnClickListener(v -> {
                    Appointment updated = repo.declineReschedule(appt.getId());
                    if (updated != null) {
                        NotificationHelper.notifyRescheduleDeclined(this, updated);
                        renderAlerts();
                        Snackbar.make(binding.getRoot(),
                                R.string.clinic_reschedule_declined_snackbar,
                                Snackbar.LENGTH_SHORT).show();
                    }
                });

                if (appt.getPatientId() != null && !appt.getPatientId().isEmpty()) {
                    row.getRoot().setOnClickListener(v ->
                            PatientDetailActivity.start(this, appt.getPatientId()));
                }
                binding.rescheduleContainer.addView(row.getRoot());
            }
        }

        if (regularBookings.isEmpty()) {
            binding.tvIncomingHeader.setVisibility(View.GONE);
        } else {
            binding.tvIncomingHeader.setVisibility(View.VISIBLE);
            long today = DateUtils.todayMidnight();
            for (Appointment appt : regularBookings) {
                ItemClinicNotificationBinding row = ItemClinicNotificationBinding.inflate(
                        inflater, binding.incomingContainer, false);
                row.tvAlertTitle.setText(appt.getPatientName());

                if (appt.isCheckedIn()) {
                    row.tvAlertBadge.setText("Checked In");
                    row.tvAlertBadge.setBackgroundResource(R.drawable.bg_chip_completed);
                    row.tvAlertBadge.setTextColor(
                            ContextCompat.getColor(this, R.color.badge_completed_text));
                } else if (DateUtils.isSameDay(appt.getDateMillis(), today)) {
                    row.tvAlertBadge.setText("Today");
                    row.tvAlertBadge.setBackgroundResource(R.drawable.bg_chip_upcoming);
                    row.tvAlertBadge.setTextColor(
                            ContextCompat.getColor(this, R.color.badge_upcoming_text));
                } else {
                    row.tvAlertBadge.setText("Upcoming");
                    row.tvAlertBadge.setBackgroundResource(R.drawable.bg_chip_completed);
                    row.tvAlertBadge.setTextColor(
                            ContextCompat.getColor(this, R.color.badge_completed_text));
                }

                row.tvAlertSchedule.setText(
                        appt.getFormattedDate() + " at " + appt.getTime()
                                + " · " + appt.getDoctor().getDoctorName());
                row.tvAlertDetail.setText("Reason: "
                        + (appt.getReason().isEmpty() ? "General consultation" : appt.getReason()));
                row.layoutRescheduleActions.setVisibility(View.GONE);

                if (appt.getPatientId() != null && !appt.getPatientId().isEmpty()) {
                    row.getRoot().setOnClickListener(v ->
                            PatientDetailActivity.start(this, appt.getPatientId()));
                }
                binding.incomingContainer.addView(row.getRoot());
            }
        }
    }
}
