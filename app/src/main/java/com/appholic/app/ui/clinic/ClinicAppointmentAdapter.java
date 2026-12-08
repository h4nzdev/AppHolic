package com.appholic.app.ui.clinic;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.appholic.app.R;
import com.appholic.app.databinding.ItemClinicAppointmentBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class ClinicAppointmentAdapter
        extends RecyclerView.Adapter<ClinicAppointmentAdapter.ViewHolder> {

    public interface OnClinicActionListener {
        void onCheckIn(Appointment appointment);
        void onComplete(Appointment appointment);
        void onCancel(Appointment appointment);
        void onApproveReschedule(Appointment appointment);
        void onDeclineReschedule(Appointment appointment);
    }

    private final List<Appointment> items = new ArrayList<>();
    private final OnClinicActionListener listener;

    public ClinicAppointmentAdapter(OnClinicActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Appointment> appointments) {
        items.clear();
        items.addAll(appointments);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemClinicAppointmentBinding binding = ItemClinicAppointmentBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemClinicAppointmentBinding binding;

        ViewHolder(ItemClinicAppointmentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Appointment appointment) {
            Context context = binding.getRoot().getContext();
            binding.tvPatientAvatar.setText(appointment.getPatientInitials());
            binding.tvPatientName.setText(appointment.getPatientName());
            binding.tvPatientMeta.setText(context.getString(
                    R.string.result_doctor_detail,
                    appointment.getPatientId(),
                    appointment.getDoctor().getDoctorName()));
            binding.tvDate.setText(appointment.getFormattedDate());
            binding.tvTime.setText(appointment.getTime());
            binding.tvReason.setText(context.getString(R.string.reason_prefix, appointment.getReason()));

            String notes = appointment.getClinicNotes();
            if (appointment.isPendingReschedule()) {
                binding.tvClinicNotes.setText(context.getString(
                        R.string.clinic_reschedule_request_label,
                        appointment.getFormattedRequestedDate(),
                        appointment.getRequestedTime()));
                binding.tvClinicNotes.setTextColor(
                        ContextCompat.getColor(context, R.color.accent_amber_dark));
                binding.tvClinicNotes.setVisibility(View.VISIBLE);
            } else if (appointment.isCheckedIn() && appointment.getCheckedInAtMillis() > 0) {
                binding.tvClinicNotes.setText(context.getString(
                        R.string.checked_in_at_label,
                        DateUtils.formatDateTime(appointment.getCheckedInAtMillis())));
                binding.tvClinicNotes.setTextColor(
                        ContextCompat.getColor(context, R.color.brand_teal_dark));
                binding.tvClinicNotes.setVisibility(View.VISIBLE);
            } else if (notes != null && !notes.isEmpty()) {
                binding.tvClinicNotes.setText("Notes: " + notes);
                binding.tvClinicNotes.setTextColor(
                        ContextCompat.getColor(context, R.color.brand_teal_dark));
                binding.tvClinicNotes.setVisibility(View.VISIBLE);
            } else {
                binding.tvClinicNotes.setVisibility(View.GONE);
            }

            if (appointment.getStatus() == Appointment.Status.UPCOMING) {
                binding.actionsRow.setVisibility(View.VISIBLE);
                if (appointment.isPendingReschedule()) {
                    binding.tvStatus.setText(R.string.status_reschedule_pending);
                    binding.tvStatus.setBackgroundResource(R.drawable.bg_chip_upcoming);
                    binding.tvStatus.setTextColor(
                            ContextCompat.getColor(context, R.color.badge_upcoming_text));
                    binding.btnSecondaryAction.setText(R.string.action_decline_reschedule);
                    binding.btnSecondaryAction.setOnClickListener(
                            v -> listener.onDeclineReschedule(appointment));
                    binding.btnPrimaryAction.setText(R.string.action_approve_reschedule);
                    binding.btnPrimaryAction.setOnClickListener(
                            v -> listener.onApproveReschedule(appointment));
                } else if (appointment.isCheckedIn()) {
                    binding.tvStatus.setText(R.string.status_checked_in);
                    binding.tvStatus.setBackgroundResource(R.drawable.bg_chip_completed);
                    binding.tvStatus.setTextColor(
                            ContextCompat.getColor(context, R.color.badge_completed_text));
                    binding.btnSecondaryAction.setText(R.string.action_cancel);
                    binding.btnSecondaryAction.setOnClickListener(v -> listener.onCancel(appointment));
                    binding.btnPrimaryAction.setText(R.string.action_complete_visit);
                    binding.btnPrimaryAction.setOnClickListener(v -> listener.onComplete(appointment));
                } else {
                    binding.tvStatus.setText(R.string.status_upcoming);
                    binding.tvStatus.setBackgroundResource(R.drawable.bg_chip_upcoming);
                    binding.tvStatus.setTextColor(
                            ContextCompat.getColor(context, R.color.badge_upcoming_text));
                    binding.btnSecondaryAction.setText(R.string.action_cancel);
                    binding.btnSecondaryAction.setOnClickListener(v -> listener.onCancel(appointment));
                    binding.btnPrimaryAction.setText(R.string.action_check_in);
                    binding.btnPrimaryAction.setOnClickListener(v -> listener.onCheckIn(appointment));
                }
            } else if (appointment.getStatus() == Appointment.Status.COMPLETED) {
                binding.tvStatus.setText(R.string.status_completed);
                binding.tvStatus.setBackgroundResource(R.drawable.bg_chip_completed);
                binding.tvStatus.setTextColor(
                        ContextCompat.getColor(context, R.color.badge_completed_text));
                binding.actionsRow.setVisibility(View.GONE);
            } else {
                binding.tvStatus.setText(R.string.status_cancelled);
                binding.tvStatus.setBackgroundResource(R.drawable.bg_chip_cancelled);
                binding.tvStatus.setTextColor(
                        ContextCompat.getColor(context, R.color.badge_cancelled_text));
                binding.actionsRow.setVisibility(View.GONE);
            }
        }
    }
}
