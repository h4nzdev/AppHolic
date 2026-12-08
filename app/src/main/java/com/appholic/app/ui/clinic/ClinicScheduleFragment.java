package com.appholic.app.ui.clinic;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.FragmentClinicScheduleBinding;
import com.appholic.app.databinding.ItemScheduleDoctorSlotsBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.ClinicStaff;
import com.appholic.app.model.DoctorClinic;
import com.appholic.app.ui.appointments.DateChipAdapter;
import com.appholic.app.util.DateUtils;
import com.appholic.app.util.NotificationHelper;
import com.appholic.app.util.ReminderScheduler;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ClinicScheduleFragment extends Fragment
        implements ClinicAppointmentAdapter.OnClinicActionListener {

    private enum FilterMode {
        ALL, UPCOMING, CHECKED_IN, COMPLETED, CANCELLED
    }

    private FragmentClinicScheduleBinding binding;
    private DateChipAdapter dateChipAdapter;
    private ClinicAppointmentAdapter appointmentAdapter;
    private FilterMode filterMode = FilterMode.ALL;
    private long selectedDateMillis = -1L;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentClinicScheduleBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        List<Long> dates = new ArrayList<>();
        long today = DateUtils.todayMidnight();
        for (int i = -1; i <= 12; i++) {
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
                dateMillis -> MockDataRepository.getInstance().hasClinicAppointmentOnDate(dateMillis)
        );
        binding.rvDates.setAdapter(dateChipAdapter);

        appointmentAdapter = new ClinicAppointmentAdapter(this);
        binding.rvSchedule.setAdapter(appointmentAdapter);

        View.OnClickListener openAvailability = v -> {
            long targetDate = selectedDateMillis != -1L
                    ? selectedDateMillis
                    : DateUtils.todayMidnight();
            Intent intent = new Intent(requireContext(), ClinicAvailabilityActivity.class);
            intent.putExtra(ClinicAvailabilityActivity.EXTRA_DATE_MILLIS, targetDate);
            startActivity(intent);
        };
        binding.btnManageSlots.setOnClickListener(openAvailability);
        binding.cardAvailabilityBanner.setOnClickListener(openAvailability);

        binding.tvViewAllDoctors.setOnClickListener(v -> {
            if (getActivity() instanceof ClinicMainActivity) {
                ((ClinicMainActivity) getActivity()).selectTab(R.id.clinic_nav_doctors);
            }
        });

        binding.chipGroupFilters.setOnCheckedStateChangeListener((group, checkedIds) -> {
            int id = checkedIds.isEmpty() ? R.id.chipAll : checkedIds.get(0);
            if (id == R.id.chipUpcoming) {
                filterMode = FilterMode.UPCOMING;
            } else if (id == R.id.chipCheckedIn) {
                filterMode = FilterMode.CHECKED_IN;
            } else if (id == R.id.chipCompleted) {
                filterMode = FilterMode.COMPLETED;
            } else if (id == R.id.chipCancelled) {
                filterMode = FilterMode.CANCELLED;
            } else {
                filterMode = FilterMode.ALL;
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
        long slotDate = selectedDateMillis != -1L ? selectedDateMillis : DateUtils.todayMidnight();

        if (selectedDateMillis == -1L) {
            binding.tvScheduleDateLabel.setText("Showing all dates · slots for Today");
        } else {
            binding.tvScheduleDateLabel.setText("Filtered: " + DateUtils.formatFullDate(selectedDateMillis));
        }

        renderAvailabilityAndDoctorSlots(repo, slotDate);

        List<Appointment> all = repo.getClinicAppointments();
        List<Appointment> filtered = new ArrayList<>();

        for (Appointment appointment : all) {
            if (selectedDateMillis != -1L
                    && !DateUtils.isSameDay(appointment.getDateMillis(), selectedDateMillis)) {
                continue;
            }
            if (matchesFilter(appointment)) {
                filtered.add(appointment);
            }
        }

        appointmentAdapter.submitList(filtered);
        boolean isEmpty = filtered.isEmpty();
        binding.emptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        binding.rvSchedule.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    private void renderAvailabilityAndDoctorSlots(MockDataRepository repo, long slotDate) {
        boolean unavailable = repo.isDateUnavailable(slotDate);
        List<String> allSlots = repo.getAllTimeSlotsForDate(slotDate);
        int openCount = 0;
        for (String slot : allSlots) {
            if (!unavailable && !repo.isSlotBlocked(slotDate, slot)) {
                openCount++;
            }
        }

        String dateLabel = DateUtils.isSameDay(slotDate, DateUtils.todayMidnight())
                ? "Today"
                : DateUtils.formatFullDate(slotDate);

        if (unavailable) {
            binding.tvAvailabilityBannerTitle.setText("Clinic Unavailable · " + dateLabel);
            binding.tvAvailabilityBannerSub.setText("Date marked closed · tap Edit to reopen");
        } else {
            binding.tvAvailabilityBannerTitle.setText("Clinic Open · " + dateLabel);
            binding.tvAvailabilityBannerSub.setText(
                    openCount + " open slots · tap any time below to toggle");
        }

        // Collect booked slots per doctor for this date
        List<Appointment> allAppts = repo.getClinicAppointments();
        ClinicStaff staff = repo.getCurrentClinicStaff();
        List<DoctorClinic> doctors = repo.getDoctorsByClinic(staff.getClinicName());

        binding.doctorSlotsContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        float density = getResources().getDisplayMetrics().density;
        int padH = (int) (10 * density);
        int padV = (int) (6 * density);
        int marginEnd = (int) (6 * density);

        for (DoctorClinic doc : doctors) {
            ItemScheduleDoctorSlotsBinding card = ItemScheduleDoctorSlotsBinding.inflate(
                    inflater, binding.doctorSlotsContainer, false);
            card.tvDoctorAvatar.setText(doc.getInitials());
            card.tvDoctorAvatar.setBackgroundTintList(ColorStateList.valueOf(doc.getAvatarColor()));
            card.tvDoctorName.setText(doc.getDoctorName());
            card.tvDoctorSpecialty.setText(doc.getSpecialty()
                    + " · PHP " + String.format(Locale.US, "%.0f", doc.getServiceFee()));

            Set<String> bookedTimes = new HashSet<>();
            for (Appointment appt : allAppts) {
                if (appt.getStatus() != Appointment.Status.CANCELLED
                        && appt.getDoctor().getId() == doc.getId()
                        && DateUtils.isSameDay(appt.getDateMillis(), slotDate)) {
                    bookedTimes.add(appt.getTime());
                }
            }

            card.slotPillsContainer.removeAllViews();
            for (String slot : allSlots) {
                boolean isBlocked = unavailable || repo.isSlotBlocked(slotDate, slot);
                boolean isBooked = bookedTimes.contains(slot);

                TextView pill = new TextView(requireContext());
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                params.setMarginEnd(marginEnd);
                pill.setLayoutParams(params);
                pill.setPadding(padH, padV, padH, padV);
                pill.setGravity(Gravity.CENTER);
                pill.setText(slot);
                pill.setTextAppearance(R.style.TextAppearance_AppHolic_LabelMd);

                if (isBooked) {
                    pill.setBackgroundResource(R.drawable.bg_slot_pill_booked);
                    pill.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_teal_dark));
                } else if (isBlocked) {
                    pill.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.transparent));
                    pill.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
                    pill.setAlpha(0.45f);
                } else {
                    pill.setBackgroundResource(R.drawable.bg_slot_pill_open);
                    pill.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
                }

                pill.setOnClickListener(v -> {
                    if (unavailable) {
                        Snackbar.make(binding.getRoot(),
                                "Date is marked unavailable. Tap Edit to reopen.",
                                Snackbar.LENGTH_SHORT).show();
                        return;
                    }
                    repo.toggleSlotBlocked(slotDate, slot);
                    boolean nowBlocked = repo.isSlotBlocked(slotDate, slot);
                    renderAvailabilityAndDoctorSlots(repo, slotDate);
                    Snackbar.make(binding.getRoot(),
                            slot + (nowBlocked ? " blocked for " : " opened for ") + dateLabel,
                            Snackbar.LENGTH_SHORT).show();
                });

                card.slotPillsContainer.addView(pill);
            }

            binding.doctorSlotsContainer.addView(card.getRoot());
        }
    }

    private boolean matchesFilter(Appointment appointment) {
        switch (filterMode) {
            case UPCOMING:
                return appointment.getStatus() == Appointment.Status.UPCOMING;
            case CHECKED_IN:
                return appointment.getStatus() == Appointment.Status.UPCOMING
                        && appointment.isCheckedIn();
            case COMPLETED:
                return appointment.getStatus() == Appointment.Status.COMPLETED;
            case CANCELLED:
                return appointment.getStatus() == Appointment.Status.CANCELLED;
            case ALL:
            default:
                return true;
        }
    }

    @Override
    public void onCheckIn(Appointment appointment) {
        MockDataRepository.getInstance().checkInAppointment(appointment.getId());
        NotificationHelper.notifyCheckedIn(requireContext(), appointment);
        refreshList();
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
                requireContext(), binding.getRoot(), appointment, () -> {
                    if (dateChipAdapter != null) {
                        dateChipAdapter.notifyDataSetChanged();
                    }
                    refreshList();
                });
    }

    @Override
    public void onApproveReschedule(Appointment appointment) {
        Appointment updated = MockDataRepository.getInstance().approveReschedule(appointment.getId());
        if (updated != null) {
            NotificationHelper.notifyRescheduleApproved(requireContext(), updated);
            ReminderScheduler.scheduleForAppointment(requireContext(), updated, null);
            if (dateChipAdapter != null) {
                dateChipAdapter.notifyDataSetChanged();
            }
            refreshList();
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
            refreshList();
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
