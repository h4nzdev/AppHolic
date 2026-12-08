package com.appholic.app.ui.dashboard;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.FragmentDashboardBinding;
import com.appholic.app.databinding.ItemReminderBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.DoctorClinic;
import com.appholic.app.model.Patient;
import com.appholic.app.ui.appointments.BookingTimelineDialog;
import com.appholic.app.ui.booking.BookAppointmentActivity;
import com.appholic.app.ui.main.MainActivity;
import com.appholic.app.util.DateUtils;
import com.appholic.app.util.ReminderScheduler;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class DashboardFragment extends Fragment {

    private FragmentDashboardBinding binding;
    private final Calendar displayedMonth = Calendar.getInstance();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        displayedMonth.set(Calendar.DAY_OF_MONTH, 1);

        binding.tvViewAll.setOnClickListener(v -> switchTab(R.id.nav_appointments));
        binding.cardJourneySnapshot.setOnClickListener(v -> switchTab(R.id.nav_journey));
        binding.cardGoalSnapshot.setOnClickListener(v -> switchTab(R.id.nav_journey));
        binding.btnBookNew.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), BookAppointmentActivity.class)));
        binding.btnNotifications.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));

        binding.btnPrevMonth.setOnClickListener(v -> {
            displayedMonth.add(Calendar.MONTH, -1);
            renderCalendar();
        });
        binding.btnNextMonth.setOnClickListener(v -> {
            displayedMonth.add(Calendar.MONTH, 1);
            renderCalendar();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        renderDashboard();
    }

    private void renderDashboard() {
        if (binding == null) {
            return;
        }
        MockDataRepository repo = MockDataRepository.getInstance();
        Patient patient = repo.getCurrentPatient();

        binding.tvGreetingLabel.setText(greetingForHour(DateUtils.hourOfDay()));
        binding.tvPatientName.setText(patient.getFirstName());

        int streak = repo.getStreakCount();
        int completed = repo.getCarePlanCompleted();
        int totalGoal = Math.max(1, repo.getCarePlanTotal());

        binding.tvTopStreakCount.setText(String.valueOf(streak));
        binding.tvTopCompletedCount.setText(String.valueOf(completed));
        binding.tvStreakTitle.setText(streak == 1 ? "1 visit" : streak + " visits");
        binding.tvCareGoalRatio.setText(completed + " / " + totalGoal);

        List<MockDataRepository.ReminderAlert> alerts = repo.getReminderAlerts();
        binding.tvNotificationBadge.setText(String.valueOf(alerts.size()));
        binding.tvNotificationBadge.setVisibility(alerts.isEmpty() ? View.GONE : View.VISIBLE);

        renderCalendar();

        Appointment upcoming = repo.getUpcomingAppointment();
        if (upcoming != null) {
            binding.cardUpcoming.setVisibility(View.VISIBLE);
            binding.cardNoUpcoming.setVisibility(View.GONE);

            DoctorClinic doctor = upcoming.getDoctor();
            binding.tvDoctorAvatar.setText(doctor.getInitials());
            binding.tvDoctorAvatar.setBackgroundTintList(ColorStateList.valueOf(doctor.getAvatarColor()));
            binding.tvDoctorName.setText(doctor.getDoctorName());
            binding.tvDoctorSpecialty.setText(doctor.getSpecialty());
            binding.tvClinicLocation.setText(
                    getString(R.string.result_doctor_detail, doctor.getClinicName(), doctor.getLocation()));
            binding.tvApptDate.setText(upcoming.getFormattedDate());
            binding.tvApptTime.setText(upcoming.getTime());
            binding.tvAppointmentReason.setText(upcoming.getReason());
            if (upcoming.isPendingReschedule()) {
                binding.tvStatusUpcoming.setText(R.string.status_reschedule_pending);
                binding.tvReminderNotice.setText(getString(
                        R.string.patient_reschedule_pending_label,
                        upcoming.getFormattedRequestedDate(),
                        upcoming.getRequestedTime()));
            } else if (upcoming.isCheckedIn()) {
                binding.tvStatusUpcoming.setText(R.string.status_checked_in);
                binding.tvReminderNotice.setText(getString(
                        R.string.checked_in_at_label,
                        DateUtils.formatDateTime(upcoming.getCheckedInAtMillis())));
            } else {
                binding.tvStatusUpcoming.setText(R.string.status_upcoming);
                binding.tvReminderNotice.setText(
                        getString(R.string.reminder_set, getString(R.string.reminder_one_hour)));
            }

            binding.btnReschedule.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), BookAppointmentActivity.class);
                intent.putExtra(BookAppointmentActivity.EXTRA_APPOINTMENT_ID, upcoming.getId());
                startActivity(intent);
            });
            View.OnClickListener detailsClick = v -> showAppointmentDetails(upcoming);
            binding.btnViewDetails.setOnClickListener(detailsClick);
            binding.cardUpcoming.setOnClickListener(detailsClick);
        } else {
            binding.cardUpcoming.setVisibility(View.GONE);
            binding.cardNoUpcoming.setVisibility(View.VISIBLE);
        }

        binding.remindersContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (MockDataRepository.ReminderAlert alert : alerts) {
            ItemReminderBinding item = ItemReminderBinding.inflate(
                    inflater, binding.remindersContainer, false);
            item.tvReminderTitle.setText(alert.getTitle());
            item.tvReminderDetail.setText(alert.getDetail());
            item.getRoot().setOnClickListener(v -> switchTab(R.id.nav_appointments));
            binding.remindersContainer.addView(item.getRoot());
        }
    }

    private void renderCalendar() {
        if (binding == null) {
            return;
        }
        String monthTitle = new SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                .format(displayedMonth.getTime())
                .toUpperCase(Locale.getDefault());
        binding.tvCalendarMonth.setText(monthTitle);

        binding.calendarGrid.removeAllViews();

        List<Appointment> myAppointments = MockDataRepository.getInstance().getAppointments();
        long todayMillis = DateUtils.todayMidnight();

        Calendar cal = (Calendar) displayedMonth.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        // Monday = 0, Tuesday = 1, ..., Sunday = 6
        int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
        int leadingBlanks = (dayOfWeek == Calendar.SUNDAY) ? 6 : (dayOfWeek - Calendar.MONDAY);
        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        float density = getResources().getDisplayMetrics().density;
        int cellHeightPx = (int) (44 * density);
        int tileMarginPx = (int) (3 * density);

        for (int i = 0; i < leadingBlanks; i++) {
            View empty = new View(requireContext());
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = cellHeightPx;
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            empty.setLayoutParams(params);
            binding.calendarGrid.addView(empty);
        }

        int white = ContextCompat.getColor(requireContext(), R.color.white);
        int tealDark = ContextCompat.getColor(requireContext(), R.color.brand_teal_dark);
        int textPrimary = ContextCompat.getColor(requireContext(), R.color.text_primary);

        for (int day = 1; day <= daysInMonth; day++) {
            cal.set(Calendar.DAY_OF_MONTH, day);
            long cellMillis = cal.getTimeInMillis();
            boolean isToday = DateUtils.isSameDay(cellMillis, todayMillis);

            Appointment dayAppt = findAppointmentOnDay(myAppointments, cellMillis);

            FrameLayout cell = new FrameLayout(requireContext());
            GridLayout.LayoutParams cellParams = new GridLayout.LayoutParams();
            cellParams.width = 0;
            cellParams.height = cellHeightPx;
            cellParams.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            cellParams.setMargins(tileMarginPx, tileMarginPx, tileMarginPx, tileMarginPx);
            cell.setLayoutParams(cellParams);

            TextView tvDay = new TextView(requireContext());
            FrameLayout.LayoutParams tvParams = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            tvDay.setLayoutParams(tvParams);
            tvDay.setGravity(Gravity.CENTER);
            tvDay.setText(String.valueOf(day));
            tvDay.setTextSize(13f);

            if (dayAppt != null && dayAppt.getStatus() == Appointment.Status.COMPLETED) {
                tvDay.setBackgroundResource(R.drawable.bg_calendar_day_amber);
                tvDay.setTextColor(white);
                tvDay.setTypeface(null, Typeface.BOLD);
            } else if (dayAppt != null && dayAppt.getStatus() == Appointment.Status.UPCOMING) {
                tvDay.setBackgroundResource(R.drawable.bg_calendar_day_teal);
                tvDay.setTextColor(white);
                tvDay.setTypeface(null, Typeface.BOLD);
            } else if (isToday) {
                tvDay.setBackgroundResource(R.drawable.bg_calendar_day_today);
                tvDay.setTextColor(tealDark);
                tvDay.setTypeface(null, Typeface.BOLD);
            } else {
                tvDay.setBackgroundResource(R.drawable.bg_calendar_day_default);
                tvDay.setTextColor(textPrimary);
                tvDay.setTypeface(null, Typeface.NORMAL);
            }

            if (dayAppt != null) {
                final Appointment target = dayAppt;
                cell.setOnClickListener(v -> showAppointmentDetails(target));
            }

            cell.addView(tvDay);
            binding.calendarGrid.addView(cell);
        }
    }

    private Appointment findAppointmentOnDay(List<Appointment> appointments, long dayMillis) {
        Appointment fallback = null;
        for (Appointment appt : appointments) {
            if (appt.getStatus() == Appointment.Status.CANCELLED) {
                continue;
            }
            if (DateUtils.isSameDay(appt.getDateMillis(), dayMillis)) {
                if (appt.getStatus() == Appointment.Status.COMPLETED) {
                    return appt;
                }
                fallback = appt;
            }
        }
        return fallback;
    }

    private void showAppointmentDetails(Appointment appointment) {
        BookingTimelineDialog.show(requireContext(), appointment);
    }

    private void showNotificationsDialog() {
        List<MockDataRepository.ReminderAlert> alerts =
                MockDataRepository.getInstance().getReminderAlerts();
        String message;
        if (alerts.isEmpty()) {
            message = getString(R.string.no_upcoming_body);
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < alerts.size(); i++) {
                MockDataRepository.ReminderAlert alert = alerts.get(i);
                sb.append(alert.getTitle()).append("\n").append(alert.getDetail());
                if (i < alerts.size() - 1) {
                    sb.append("\n\n");
                }
            }
            message = sb.toString();
        }
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.section_reminders)
                .setMessage(message)
                .setPositiveButton(R.string.action_close, null);

        Appointment upcoming = MockDataRepository.getInstance().getUpcomingAppointment();
        if (upcoming != null) {
            builder.setNeutralButton(R.string.action_test_reminder, (d, w) -> {
                ReminderScheduler.sendImmediateReminder(requireContext(), upcoming);
                if (binding != null) {
                    Snackbar.make(binding.getRoot(),
                            R.string.test_reminder_sent, Snackbar.LENGTH_SHORT).show();
                }
            });
        }
        builder.show();
    }

    private int greetingForHour(int hour) {
        if (hour < 12) {
            return R.string.greeting_morning;
        } else if (hour < 17) {
            return R.string.greeting_afternoon;
        }
        return R.string.greeting_evening;
    }

    private void switchTab(int menuId) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).selectTab(menuId);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
