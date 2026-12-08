package com.appholic.app.ui.clinic;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.FragmentClinicDashboardBinding;
import com.appholic.app.databinding.ItemDoctorBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.ClinicStaff;
import com.appholic.app.model.DoctorClinic;
import com.appholic.app.util.DateUtils;
import com.appholic.app.util.NotificationHelper;
import com.appholic.app.util.ReminderScheduler;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;
import java.util.Locale;

public class ClinicDashboardFragment extends Fragment
        implements ClinicAppointmentAdapter.OnClinicActionListener {

    private FragmentClinicDashboardBinding binding;
    private ClinicAppointmentAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentClinicDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adapter = new ClinicAppointmentAdapter(this);
        binding.rvQueue.setAdapter(adapter);

        binding.tvManageSlots.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), ClinicAvailabilityActivity.class);
            intent.putExtra(ClinicAvailabilityActivity.EXTRA_DATE_MILLIS, DateUtils.todayMidnight());
            startActivity(intent);
        });

        binding.layoutClinicHeaderProfile.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), EditClinicProfileActivity.class)));

        binding.tvEditClinicQuick.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), EditClinicProfileActivity.class)));

        binding.btnClinicNotifications.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ClinicNotificationsActivity.class)));

        binding.tvViewAllSchedule.setOnClickListener(v -> {
            if (getActivity() instanceof ClinicMainActivity) {
                ((ClinicMainActivity) getActivity()).selectTab(R.id.clinic_nav_schedule);
            }
        });

        binding.tvViewAllDoctors.setOnClickListener(v -> {
            if (getActivity() instanceof ClinicMainActivity) {
                ((ClinicMainActivity) getActivity()).selectTab(R.id.clinic_nav_doctors);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        renderQueue();
    }

    private void renderQueue() {
        if (binding == null) {
            return;
        }
        MockDataRepository repo = MockDataRepository.getInstance();
        ClinicStaff staff = repo.getCurrentClinicStaff();
        binding.tvClinicAvatar.setText(staff.getInitials());
        binding.tvClinicName.setText(staff.getClinicName());
        binding.tvDoctorOccupation.setText(
                staff.getName() + " · " + staff.getRole()
                        + " · PHP " + String.format(Locale.US, "%.0f", staff.getDefaultServiceFee()));

        List<Appointment> incoming = repo.getRecentClinicBookings();
        binding.tvClinicNotifBadge.setText(String.valueOf(incoming.size()));
        binding.tvClinicNotifBadge.setVisibility(incoming.isEmpty() ? View.GONE : View.VISIBLE);

        List<Appointment> todayVisits = repo.getTodayClinicAppointments();
        int checkedIn = 0;
        for (Appointment appointment : todayVisits) {
            if (appointment.getStatus() == Appointment.Status.UPCOMING && appointment.isCheckedIn()) {
                checkedIn++;
            }
        }

        int totalCompleted = 0;
        for (Appointment appointment : repo.getClinicAppointments()) {
            if (appointment.getStatus() == Appointment.Status.COMPLETED) {
                totalCompleted++;
            }
        }

        binding.tvKpiToday.setText(String.valueOf(todayVisits.size()));
        binding.tvKpiCheckedIn.setText(checkedIn + " checked in");
        binding.tvKpiCompleted.setText(String.valueOf(totalCompleted));

        // Feed last-7-days visit counts into both mini analytics charts
        long today = DateUtils.todayMidnight();
        int[] last7Days = new int[7];
        for (int i = 0; i < 7; i++) {
            long day = DateUtils.addDays(today, -(6 - i));
            last7Days[i] = repo.getClinicVisitCountOnDate(day);
        }
        binding.chartQueueBars.setValues(last7Days);
        binding.chartCompletedSparkline.setValues(last7Days);

        renderCommitHeatmap(repo);
        renderDoctorsPreview(repo, staff);

        adapter.submitList(todayVisits);
        boolean isEmpty = todayVisits.isEmpty();
        binding.emptyQueueState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        binding.rvQueue.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    private void renderDoctorsPreview(MockDataRepository repo, ClinicStaff staff) {
        binding.dashboardDoctorsContainer.removeAllViews();
        List<DoctorClinic> roster = repo.getDoctorsByClinic(staff.getClinicName());
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        int limit = Math.min(roster.size(), 3);
        for (int i = 0; i < limit; i++) {
            DoctorClinic doc = roster.get(i);
            ItemDoctorBinding row = ItemDoctorBinding.inflate(
                    inflater, binding.dashboardDoctorsContainer, false);
            row.tvDoctorAvatar.setText(doc.getInitials());
            row.tvDoctorAvatar.setBackgroundTintList(ColorStateList.valueOf(doc.getAvatarColor()));
            row.tvDoctorName.setText(doc.getDoctorName());
            row.tvDoctorDetail.setText(doc.getSpecialty());
            row.tvDoctorLocation.setText(
                    doc.getLocation() + " · PHP " + String.format(Locale.US, "%.2f", doc.getServiceFee()));
            row.ivSelected.setVisibility(View.GONE);
            row.getRoot().setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), AddDoctorActivity.class);
                intent.putExtra(AddDoctorActivity.EXTRA_DOCTOR_ID, doc.getId());
                startActivity(intent);
            });
            binding.dashboardDoctorsContainer.addView(row.getRoot());
        }
    }

    private void renderCommitHeatmap(MockDataRepository repo) {
        binding.clinicHeatmapGrid.removeAllViews();
        int weeks = 12;
        int daysPerWeek = 7;
        int totalDays = weeks * daysPerWeek;
        long today = DateUtils.todayMidnight();
        long startDay = DateUtils.addDays(today, -(totalDays - 1));

        float density = getResources().getDisplayMetrics().density;
        int cellHeight = (int) (13 * density);
        int margin = (int) (2 * density);
        float radius = 3 * density;

        int totalTrackedVisits = 0;

        for (int row = 0; row < daysPerWeek; row++) {
            for (int col = 0; col < weeks; col++) {
                int dayOffset = col * daysPerWeek + row;
                long cellMillis = DateUtils.addDays(startDay, dayOffset);
                int visits = repo.getClinicVisitCountOnDate(cellMillis);
                totalTrackedVisits += visits;

                View square = new View(requireContext());
                GridLayout.LayoutParams params = new GridLayout.LayoutParams();
                params.width = 0;
                params.height = cellHeight;
                params.rowSpec = GridLayout.spec(row);
                params.columnSpec = GridLayout.spec(col, 1f);
                params.setMargins(margin, margin, margin, margin);
                square.setLayoutParams(params);

                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(radius);
                if (visits == 0) {
                    bg.setColor(Color.parseColor("#D2E6E3"));
                } else if (visits == 1) {
                    bg.setColor(Color.parseColor("#6EE7D8"));
                } else if (visits == 2) {
                    bg.setColor(Color.parseColor("#199B90"));
                } else {
                    bg.setColor(Color.parseColor("#0F766E"));
                }
                square.setBackground(bg);

                binding.clinicHeatmapGrid.addView(square);
            }
        }

        binding.tvHeatmapSummary.setText(totalTrackedVisits + " visits · last 12 weeks");
    }

    @Override
    public void onCheckIn(Appointment appointment) {
        MockDataRepository.getInstance().checkInAppointment(appointment.getId());
        NotificationHelper.notifyCheckedIn(requireContext(), appointment);
        renderQueue();
        if (binding != null) {
            Snackbar.make(binding.getRoot(),
                    getString(R.string.clinic_checked_in_snackbar, appointment.getPatientName()),
                    Snackbar.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onComplete(Appointment appointment) {
        Intent intent = new Intent(requireContext(), CompleteVisitActivity.class);
        intent.putExtra(CompleteVisitActivity.EXTRA_APPOINTMENT_ID, appointment.getId());
        startActivity(intent);
    }

    @Override
    public void onCancel(Appointment appointment) {
        ClinicDialogHelper.showCancelDialog(
                requireContext(), binding.getRoot(), appointment, this::renderQueue);
    }

    @Override
    public void onApproveReschedule(Appointment appointment) {
        Appointment updated = MockDataRepository.getInstance().approveReschedule(appointment.getId());
        if (updated != null) {
            NotificationHelper.notifyRescheduleApproved(requireContext(), updated);
            ReminderScheduler.scheduleForAppointment(requireContext(), updated, null);
            renderQueue();
            if (binding != null) {
                Snackbar.make(binding.getRoot(),
                        getString(R.string.clinic_reschedule_approved_snackbar, updated.getPatientName()),
                        Snackbar.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onDeclineReschedule(Appointment appointment) {
        Appointment updated = MockDataRepository.getInstance().declineReschedule(appointment.getId());
        if (updated != null) {
            NotificationHelper.notifyRescheduleDeclined(requireContext(), updated);
            renderQueue();
            if (binding != null) {
                Snackbar.make(binding.getRoot(),
                        R.string.clinic_reschedule_declined_snackbar,
                        Snackbar.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
