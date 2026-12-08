package com.appholic.app.ui.clinic;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.DialogClinicAvailabilityBinding;
import com.appholic.app.databinding.DialogCompleteVisitBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.DoctorClinic;
import com.appholic.app.util.DateUtils;
import com.appholic.app.util.NotificationHelper;
import com.appholic.app.util.ReminderScheduler;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

final class ClinicDialogHelper {

    private ClinicDialogHelper() {
    }

    static void showCompleteVisitDialog(Context context, View snackbarAnchor,
                                        Appointment appointment, Runnable onUpdated) {
        DialogCompleteVisitBinding dialogBinding =
                DialogCompleteVisitBinding.inflate(LayoutInflater.from(context));

        dialogBinding.switchRecommendFollowUp.setOnCheckedChangeListener((btn, checked) ->
                dialogBinding.tilFollowUpReason.setVisibility(checked ? View.VISIBLE : View.GONE));

        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.clinic_complete_title)
                .setView(dialogBinding.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_complete_visit, (dialog, which) -> {
                    String notes = dialogBinding.etClinicNotes.getText() == null
                            ? "" : dialogBinding.etClinicNotes.getText().toString().trim();
                    MockDataRepository repo = MockDataRepository.getInstance();
                    repo.completeAppointment(appointment.getId(), notes);
                    ReminderScheduler.cancelForAppointment(context, appointment.getId());
                    NotificationHelper.notifyVisitCompleted(context, appointment);

                    if (dialogBinding.switchRecommendFollowUp.isChecked()) {
                        String followUpReason = dialogBinding.etFollowUpReason.getText() == null
                                ? "" : dialogBinding.etFollowUpReason.getText().toString().trim();
                        if (followUpReason.isEmpty()) {
                            followUpReason = "Follow-up after " + appointment.getReason();
                        }
                        DoctorClinic doctor = appointment.getDoctor();
                        repo.addFollowUp(
                                appointment.getPatientId(),
                                doctor.getClinicName(),
                                doctor.getDoctorName(),
                                doctor.getSpecialty(),
                                DateUtils.addDays(DateUtils.todayMidnight(), 14),
                                followUpReason
                        );
                    }

                    if (onUpdated != null) {
                        onUpdated.run();
                    }
                    Snackbar.make(snackbarAnchor,
                            context.getString(R.string.clinic_visit_completed_snackbar,
                                    appointment.getPatientName()),
                            Snackbar.LENGTH_SHORT).show();
                })
                .show();
    }

    static void showCancelDialog(Context context, View snackbarAnchor,
                                 Appointment appointment, Runnable onUpdated) {
        String body = context.getString(
                R.string.cancel_dialog_body,
                appointment.getFormattedFullDate(),
                appointment.getTime(),
                appointment.getPatientName()
        );
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.cancel_dialog_title)
                .setMessage(body)
                .setNegativeButton(R.string.cancel_dialog_keep, null)
                .setPositiveButton(R.string.cancel_dialog_confirm, (d, w) -> {
                    MockDataRepository.getInstance().cancelAppointment(appointment.getId());
                    ReminderScheduler.cancelForAppointment(context, appointment.getId());
                    if (onUpdated != null) {
                        onUpdated.run();
                    }
                    Snackbar.make(snackbarAnchor,
                            R.string.cancelled_snackbar, Snackbar.LENGTH_SHORT).show();
                })
                .show();
    }

    static void showManageSlotsDialog(Context context, View snackbarAnchor, long initialDateMillis) {
        MockDataRepository repo = MockDataRepository.getInstance();
        DialogClinicAvailabilityBinding dialogBinding =
                DialogClinicAvailabilityBinding.inflate(LayoutInflater.from(context));

        final long[] activeDate = { initialDateMillis };

        Runnable renderSlots = () -> {
            dialogBinding.tvSelectedDate.setText(DateUtils.formatFullDate(activeDate[0]));
            dialogBinding.chipGroupSlots.removeAllViews();

            List<String> allSlots = repo.getAllTimeSlotsForDate(activeDate[0]);
            for (String slot : allSlots) {
                Chip chip = new Chip(
                        new ContextThemeWrapper(context, R.style.Widget_AppHolic_Chip_Filter),
                        null,
                        0
                );
                chip.setText(slot);
                chip.setCheckable(true);
                chip.setChecked(!repo.isSlotBlocked(activeDate[0], slot));
                chip.setOnCheckedChangeListener((buttonView, isChecked) ->
                        repo.setSlotBlocked(activeDate[0], slot, !isChecked));
                dialogBinding.chipGroupSlots.addView(chip);
            }
        };

        renderSlots.run();

        dialogBinding.btnChangeDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(activeDate[0]);
            DatePickerDialog picker = new DatePickerDialog(
                    context,
                    (view, year, month, dayOfMonth) -> {
                        Calendar picked = Calendar.getInstance();
                        picked.set(year, month, dayOfMonth, 0, 0, 0);
                        picked.set(Calendar.MILLISECOND, 0);
                        activeDate[0] = picked.getTimeInMillis();
                        renderSlots.run();
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
            );
            picker.getDatePicker().setMinDate(DateUtils.todayMidnight());
            picker.show();
        });

        dialogBinding.btnAddTime.setOnClickListener(v -> {
            TimePickerDialog timePicker = new TimePickerDialog(
                    context,
                    (view, hourOfDay, minute) -> {
                        Calendar cal = Calendar.getInstance();
                        cal.set(Calendar.HOUR_OF_DAY, hourOfDay);
                        cal.set(Calendar.MINUTE, minute);
                        String formatted = new SimpleDateFormat("hh:mm a", Locale.getDefault())
                                .format(cal.getTime())
                                .toUpperCase(Locale.getDefault());
                        repo.addCustomSlot(activeDate[0], formatted);
                        renderSlots.run();
                    },
                    9,
                    0,
                    false
            );
            timePicker.show();
        });

        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.clinic_availability_title)
                .setView(dialogBinding.getRoot())
                .setPositiveButton(R.string.action_done, (dialog, which) ->
                        Snackbar.make(snackbarAnchor,
                                R.string.clinic_slots_updated, Snackbar.LENGTH_SHORT).show())
                .show();
    }
}
