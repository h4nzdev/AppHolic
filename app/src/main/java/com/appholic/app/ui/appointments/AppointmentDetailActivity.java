package com.appholic.app.ui.appointments;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityAppointmentDetailBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.DoctorClinic;
import com.appholic.app.ui.booking.BookAppointmentActivity;
import com.appholic.app.util.DateUtils;
import com.appholic.app.util.ReminderScheduler;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.Locale;

public class AppointmentDetailActivity extends AppCompatActivity {

    public static final String EXTRA_APPOINTMENT_ID = "extra_appointment_id";

    private ActivityAppointmentDetailBinding binding;
    private int appointmentId = -1;

    public static void start(Context context, int appointmentId) {
        Intent intent = new Intent(context, AppointmentDetailActivity.class);
        intent.putExtra(EXTRA_APPOINTMENT_ID, appointmentId);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAppointmentDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        appointmentId = getIntent().getIntExtra(EXTRA_APPOINTMENT_ID, -1);
        if (appointmentId == -1) {
            finish();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderDetails();
    }

    private void renderDetails() {
        Appointment appointment = MockDataRepository.getInstance().getAppointmentById(appointmentId);
        if (appointment == null) {
            finish();
            return;
        }

        DoctorClinic doctor = appointment.getDoctor();
        binding.tvDoctorAvatar.setText(doctor.getInitials());
        binding.tvDoctorAvatar.setBackgroundTintList(ColorStateList.valueOf(doctor.getAvatarColor()));
        binding.tvDetailDoctor.setText(doctor.getDoctorName());
        binding.tvDetailSpecialty.setText(doctor.getSpecialty());
        binding.tvDetailClinic.setText(doctor.getClinicName() + " · " + doctor.getLocation());
        binding.tvDetailSlot.setText(appointment.getFormattedFullDate() + " at " + appointment.getTime());
        binding.tvDetailFee.setText(String.format(Locale.US, "PHP %.2f", doctor.getServiceFee()));
        binding.tvDetailReason.setText(getString(R.string.reason_prefix, appointment.getReason()));

        if (appointment.getStatus() == Appointment.Status.COMPLETED) {
            binding.tvDetailStatus.setText(R.string.status_completed);
            binding.tvDetailStatus.setBackgroundResource(R.drawable.bg_chip_completed);
            binding.tvDetailStatus.setTextColor(
                    ContextCompat.getColor(this, R.color.badge_completed_text));
        } else if (appointment.getStatus() == Appointment.Status.CANCELLED) {
            binding.tvDetailStatus.setText(R.string.status_cancelled);
            binding.tvDetailStatus.setBackgroundResource(R.drawable.bg_chip_cancelled);
            binding.tvDetailStatus.setTextColor(
                    ContextCompat.getColor(this, R.color.badge_cancelled_text));
        } else {
            binding.tvDetailStatus.setText(
                    appointment.isCheckedIn() ? "Checked In" : getString(R.string.status_upcoming));
            binding.tvDetailStatus.setBackgroundResource(R.drawable.bg_chip_upcoming);
            binding.tvDetailStatus.setTextColor(
                    ContextCompat.getColor(this, R.color.badge_upcoming_text));
        }

        if (appointment.isPendingReschedule()) {
            binding.layoutReschedulePending.setVisibility(View.VISIBLE);
            binding.tvRescheduleRequestedSlot.setText(
                    "Requested: " + DateUtils.formatFullDate(appointment.getRequestedDateMillis())
                            + " at " + appointment.getRequestedTime());
        } else {
            binding.layoutReschedulePending.setVisibility(View.GONE);
        }

        int teal = ContextCompat.getColor(this, R.color.brand_teal);
        int slate = ContextCompat.getColor(this, R.color.border_slate);

        // Step 1: Booked
        long bookedAt = appointment.getBookedAtMillis() > 0
                ? appointment.getBookedAtMillis() : appointment.getDateMillis();
        binding.tvStep1Time.setText(DateUtils.formatDateTime(bookedAt));

        // Step 2: Checked In
        boolean hasCheckedIn = appointment.getCheckedInAtMillis() > 0 || appointment.isCheckedIn();
        if (hasCheckedIn) {
            binding.dotStep2.setBackgroundResource(R.drawable.bg_circle_teal);
            binding.lineStep1.setBackgroundColor(teal);
            long checkedAt = appointment.getCheckedInAtMillis() > 0
                    ? appointment.getCheckedInAtMillis() : System.currentTimeMillis();
            binding.tvStep2Time.setText(DateUtils.formatDateTime(checkedAt));
        } else {
            binding.dotStep2.setBackgroundResource(R.drawable.bg_circle_slate);
            binding.lineStep1.setBackgroundColor(slate);
            binding.tvStep2Time.setText(R.string.timeline_pending_check_in);
        }

        // Step 3: Completed or Cancelled
        if (appointment.getStatus() == Appointment.Status.COMPLETED) {
            binding.dotStep3.setBackgroundResource(R.drawable.bg_circle_teal);
            binding.lineStep2.setBackgroundColor(teal);
            binding.tvStep3Title.setText(R.string.timeline_step_completed);
            long doneAt = appointment.getCompletedAtMillis() > 0
                    ? appointment.getCompletedAtMillis() : appointment.getDateMillis();
            StringBuilder detail = new StringBuilder(DateUtils.formatDateTime(doneAt));
            if (!appointment.getDiagnosis().isEmpty()) {
                detail.append("\nDiagnosis: ").append(appointment.getDiagnosis());
            }
            if (!appointment.getPrescription().isEmpty()) {
                detail.append("\nPrescription: ").append(appointment.getPrescription());
            }
            if (!appointment.getClinicNotes().isEmpty()) {
                detail.append("\nNotes: ").append(appointment.getClinicNotes());
            }
            if (appointment.hasReceipt()) {
                detail.append(String.format(Locale.US, "\nReceipt %s · Total: PHP %.2f (%s)",
                        appointment.getReceiptNumber(),
                        appointment.getTotalFee(),
                        appointment.getPaymentMethod()));
            }
            binding.tvStep3Time.setText(detail.toString());

            binding.btnViewReceipt.setVisibility(View.VISIBLE);
            binding.btnViewReceipt.setOnClickListener(v ->
                    ReceiptActivity.start(this, appointment.getId()));
            binding.layoutUpcomingActions.setVisibility(View.GONE);
        } else if (appointment.getStatus() == Appointment.Status.CANCELLED) {
            binding.dotStep3.setBackgroundResource(R.drawable.bg_circle_error);
            binding.lineStep2.setBackgroundColor(slate);
            binding.tvStep3Title.setText(R.string.timeline_step_cancelled);
            binding.tvStep3Time.setText(appointment.getFormattedFullDate());
            binding.btnViewReceipt.setVisibility(View.GONE);
            binding.layoutUpcomingActions.setVisibility(View.GONE);
        } else {
            binding.dotStep3.setBackgroundResource(R.drawable.bg_circle_slate);
            binding.lineStep2.setBackgroundColor(slate);
            binding.tvStep3Title.setText(R.string.timeline_step_completed);
            binding.tvStep3Time.setText(getString(
                    R.string.timeline_pending_visit,
                    appointment.getFormattedDate(),
                    appointment.getTime()));
            binding.btnViewReceipt.setVisibility(View.GONE);
            binding.layoutUpcomingActions.setVisibility(View.VISIBLE);

            binding.btnReschedule.setOnClickListener(v -> {
                Intent intent = new Intent(this, BookAppointmentActivity.class);
                intent.putExtra(BookAppointmentActivity.EXTRA_APPOINTMENT_ID, appointment.getId());
                startActivity(intent);
            });

            binding.btnCancelAppointment.setOnClickListener(v ->
                    new MaterialAlertDialogBuilder(this)
                            .setTitle(R.string.cancel_dialog_title)
                            .setMessage(getString(R.string.cancel_dialog_body,
                                    doctor.getDoctorName(),
                                    appointment.getFormattedDate(),
                                    appointment.getTime()))
                            .setNegativeButton(R.string.cancel_dialog_keep, null)
                            .setPositiveButton(R.string.cancel_dialog_confirm, (d, w) -> {
                                MockDataRepository.getInstance().cancelAppointment(appointment.getId());
                                ReminderScheduler.cancelForAppointment(this, appointment.getId());
                                renderDetails();
                                Snackbar.make(binding.getRoot(),
                                        "Appointment cancelled.",
                                        Snackbar.LENGTH_SHORT).show();
                            })
                            .show());
        }
    }
}
