package com.appholic.app.ui.appointments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.FragmentAppointmentsBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.DoctorClinic;
import com.appholic.app.ui.booking.BookAppointmentActivity;
import com.appholic.app.util.DateUtils;
import com.appholic.app.util.NotificationHelper;
import com.appholic.app.util.ReminderScheduler;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

public class AppointmentsFragment extends Fragment
        implements AppointmentAdapter.OnAppointmentActionListener {

    private FragmentAppointmentsBinding binding;
    private AppointmentAdapter appointmentAdapter;
    private DateChipAdapter dateChipAdapter;
    private Appointment.Status activeStatus = null; // null = All
    private long selectedDateMillis = -1L; // -1 = no date filter

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAppointmentsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        List<Long> dates = new ArrayList<>();
        long today = DateUtils.todayMidnight();
        for (int i = -2; i <= 11; i++) {
            dates.add(DateUtils.addDays(today, i));
        }

        dateChipAdapter = new DateChipAdapter(
                dates,
                dateMillis -> {
                    if (selectedDateMillis != -1L && DateUtils.isSameDay(selectedDateMillis, dateMillis)) {
                        selectedDateMillis = -1L;
                    } else {
                        selectedDateMillis = dateMillis;
                    }
                    dateChipAdapter.setSelectedDateMillis(selectedDateMillis);
                    refreshList();
                },
                dateMillis -> MockDataRepository.getInstance().hasAppointmentOnDate(dateMillis)
        );
        binding.rvDates.setAdapter(dateChipAdapter);

        appointmentAdapter = new AppointmentAdapter(this);
        binding.rvAppointments.setAdapter(appointmentAdapter);

        binding.fabBookAppointment.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), BookAppointmentActivity.class)));

        binding.chipGroupFilters.setOnCheckedStateChangeListener((group, checkedIds) -> {
            int checkedId = checkedIds.isEmpty() ? R.id.chipAll : checkedIds.get(0);
            if (checkedId == R.id.chipUpcoming) {
                activeStatus = Appointment.Status.UPCOMING;
            } else if (checkedId == R.id.chipCompleted) {
                activeStatus = Appointment.Status.COMPLETED;
            } else if (checkedId == R.id.chipCancelled) {
                activeStatus = Appointment.Status.CANCELLED;
            } else {
                activeStatus = null;
            }
            refreshList();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (dateChipAdapter != null) {
            dateChipAdapter.notifyDataSetChanged();
        }
        refreshList();
    }

    private void refreshList() {
        if (binding == null) {
            return;
        }
        MockDataRepository repo = MockDataRepository.getInstance();
        List<Appointment> base = activeStatus == null
                ? repo.getAppointments()
                : repo.getAppointmentsByStatus(activeStatus);

        List<Appointment> filtered = new ArrayList<>();
        for (Appointment appointment : base) {
            if (selectedDateMillis == -1L
                    || DateUtils.isSameDay(appointment.getDateMillis(), selectedDateMillis)) {
                filtered.add(appointment);
            }
        }

        appointmentAdapter.submitList(filtered);
        boolean isEmpty = filtered.isEmpty();
        binding.emptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        binding.rvAppointments.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onViewDetails(Appointment appointment) {
        BookingTimelineDialog.show(requireContext(), appointment);
    }

    @Override
    public void onReschedule(Appointment appointment) {
        Intent intent = new Intent(requireContext(), BookAppointmentActivity.class);
        intent.putExtra(BookAppointmentActivity.EXTRA_APPOINTMENT_ID, appointment.getId());
        startActivity(intent);
    }

    @Override
    public void onCancel(Appointment appointment) {
        String body = getString(
                R.string.cancel_dialog_body,
                appointment.getFormattedFullDate(),
                appointment.getTime(),
                appointment.getDoctor().getDoctorName()
        );
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.cancel_dialog_title)
                .setMessage(body)
                .setNegativeButton(R.string.cancel_dialog_keep, null)
                .setPositiveButton(R.string.cancel_dialog_confirm, (dialog, which) -> {
                    MockDataRepository.getInstance().cancelAppointment(appointment.getId());
                    ReminderScheduler.cancelForAppointment(requireContext(), appointment.getId());
                    if (dateChipAdapter != null) {
                        dateChipAdapter.notifyDataSetChanged();
                    }
                    refreshList();
                    if (binding != null) {
                        Snackbar.make(binding.getRoot(),
                                R.string.cancelled_snackbar, Snackbar.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
