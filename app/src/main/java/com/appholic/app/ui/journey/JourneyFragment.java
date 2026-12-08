package com.appholic.app.ui.journey;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.FragmentJourneyBinding;
import com.appholic.app.databinding.ItemAppointmentBinding;
import com.appholic.app.databinding.ItemFollowUpBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.DoctorClinic;
import com.appholic.app.model.FollowUpItem;
import com.appholic.app.ui.appointments.BookingTimelineDialog;
import com.appholic.app.ui.appointments.ReceiptActivity;
import com.appholic.app.ui.booking.BookAppointmentActivity;

import java.util.List;

public class JourneyFragment extends Fragment {

    private FragmentJourneyBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentJourneyBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        renderJourney();
    }

    private void renderJourney() {
        if (binding == null) {
            return;
        }
        MockDataRepository repo = MockDataRepository.getInstance();

        binding.tvStreakHeroTitle.setText(
                getString(R.string.streak_hero_title, repo.getStreakCount()));

        int completed = repo.getCarePlanCompleted();
        int total = Math.max(1, repo.getCarePlanTotal());
        binding.tvProgressValue.setText(
                getString(R.string.progress_value, completed, total));
        binding.progressCarePlan.setMax(total);
        binding.progressCarePlan.setProgress(completed);

        LayoutInflater inflater = LayoutInflater.from(requireContext());

        // Recommended follow-ups
        List<FollowUpItem> followUps = repo.getFollowUps();
        binding.followUpsContainer.removeAllViews();
        binding.tvNoFollowUps.setVisibility(followUps.isEmpty() ? View.VISIBLE : View.GONE);
        for (FollowUpItem item : followUps) {
            ItemFollowUpBinding row = ItemFollowUpBinding.inflate(
                    inflater, binding.followUpsContainer, false);
            row.tvFollowUpReason.setText(item.getReason());
            row.tvFollowUpDoctor.setText(getString(
                    R.string.follow_up_recommended,
                    item.getDoctorName() + " · " + item.getClinicName()));
            row.tvFollowUpDate.setText(item.getFormattedDate());

            if (item.isBooked()) {
                row.tvFollowUpBadge.setVisibility(View.VISIBLE);
                row.btnBookFollowUp.setVisibility(View.GONE);
            } else {
                row.tvFollowUpBadge.setVisibility(View.GONE);
                row.btnBookFollowUp.setVisibility(View.VISIBLE);
                row.btnBookFollowUp.setOnClickListener(v -> {
                    Intent intent = new Intent(requireContext(), BookAppointmentActivity.class);
                    intent.putExtra(BookAppointmentActivity.EXTRA_FOLLOW_UP_ID, item.getId());
                    startActivity(intent);
                });
            }
            binding.followUpsContainer.addView(row.getRoot());
        }

        // Completed visits
        List<Appointment> completedVisits = repo.getCompletedAppointments();
        binding.completedContainer.removeAllViews();
        binding.emptyCompletedState.setVisibility(completedVisits.isEmpty() ? View.VISIBLE : View.GONE);
        for (Appointment visit : completedVisits) {
            ItemAppointmentBinding row = ItemAppointmentBinding.inflate(
                    inflater, binding.completedContainer, false);
            DoctorClinic doctor = visit.getDoctor();
            row.tvDoctorAvatar.setText(doctor.getInitials());
            row.tvDoctorAvatar.setBackgroundTintList(
                    ColorStateList.valueOf(doctor.getAvatarColor()));
            row.tvDoctorName.setText(doctor.getDoctorName());
            row.tvSpecialty.setText(doctor.getSpecialty());
            row.tvClinicName.setText(doctor.getClinicName());
            row.tvAppointmentDate.setText(visit.getFormattedDate());
            row.tvAppointmentTime.setText(visit.getTime());
            row.tvReason.setText(getString(R.string.reason_prefix, visit.getReason()));
            row.tvStatus.setText(R.string.status_completed);
            row.tvStatus.setBackgroundResource(R.drawable.bg_chip_completed);
            row.tvStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.badge_completed_text));
            row.actionsRow.setVisibility(View.GONE);
            row.btnDownloadReceipt.setVisibility(View.VISIBLE);
            row.btnDownloadReceipt.setOnClickListener(v ->
                    ReceiptActivity.start(requireContext(), visit.getId()));
            row.cardAppointment.setOnClickListener(v ->
                    BookingTimelineDialog.show(requireContext(), visit));
            binding.completedContainer.addView(row.getRoot());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
