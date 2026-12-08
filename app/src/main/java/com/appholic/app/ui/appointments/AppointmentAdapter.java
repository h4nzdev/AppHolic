package com.appholic.app.ui.appointments;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.appholic.app.R;
import com.appholic.app.databinding.ItemAppointmentBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.DoctorClinic;
import com.appholic.app.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class AppointmentAdapter extends RecyclerView.Adapter<AppointmentAdapter.AppointmentViewHolder> {

    public interface OnAppointmentActionListener {
        void onViewDetails(Appointment appointment);
        void onReschedule(Appointment appointment);
        void onCancel(Appointment appointment);
    }

    private final List<Appointment> items = new ArrayList<>();
    private final OnAppointmentActionListener listener;

    public AppointmentAdapter(OnAppointmentActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Appointment> appointments) {
        items.clear();
        items.addAll(appointments);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AppointmentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAppointmentBinding binding = ItemAppointmentBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new AppointmentViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull AppointmentViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class AppointmentViewHolder extends RecyclerView.ViewHolder {
        private final ItemAppointmentBinding binding;

        AppointmentViewHolder(ItemAppointmentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Appointment appointment) {
            Context context = binding.getRoot().getContext();
            DoctorClinic doctor = appointment.getDoctor();

            binding.tvDoctorAvatar.setText(doctor.getInitials());
            binding.tvDoctorAvatar.setBackgroundTintList(
                    ColorStateList.valueOf(doctor.getAvatarColor()));
            binding.tvDoctorName.setText(doctor.getDoctorName());
            binding.tvSpecialty.setText(doctor.getSpecialty());
            binding.tvClinicName.setText(doctor.getClinicName());
            binding.tvAppointmentDate.setText(appointment.getFormattedDate());
            binding.tvAppointmentTime.setText(appointment.getTime());
            binding.tvReason.setText(context.getString(R.string.reason_prefix, appointment.getReason()));

            switch (appointment.getStatus()) {
                case UPCOMING:
                    if (appointment.isPendingReschedule()) {
                        binding.tvStatus.setText(R.string.status_reschedule_pending);
                        binding.tvStatus.setBackgroundResource(R.drawable.bg_chip_upcoming);
                        binding.tvStatus.setTextColor(
                                ContextCompat.getColor(context, R.color.badge_upcoming_text));
                        binding.tvCheckedInTime.setText(context.getString(
                                R.string.patient_reschedule_pending_label,
                                appointment.getFormattedRequestedDate(),
                                appointment.getRequestedTime()));
                        binding.tvCheckedInTime.setTextColor(
                                ContextCompat.getColor(context, R.color.accent_amber_dark));
                        binding.tvCheckedInTime.setVisibility(View.VISIBLE);
                    } else if (appointment.isCheckedIn()) {
                        binding.tvStatus.setText(R.string.status_checked_in);
                        binding.tvStatus.setBackgroundResource(R.drawable.bg_chip_completed);
                        binding.tvStatus.setTextColor(
                                ContextCompat.getColor(context, R.color.badge_completed_text));
                        if (appointment.getCheckedInAtMillis() > 0) {
                            binding.tvCheckedInTime.setText(context.getString(
                                    R.string.checked_in_at_label,
                                    DateUtils.formatDateTime(appointment.getCheckedInAtMillis())));
                            binding.tvCheckedInTime.setTextColor(
                                    ContextCompat.getColor(context, R.color.brand_teal));
                            binding.tvCheckedInTime.setVisibility(View.VISIBLE);
                        } else {
                            binding.tvCheckedInTime.setVisibility(View.GONE);
                        }
                    } else {
                        binding.tvStatus.setText(R.string.status_upcoming);
                        binding.tvStatus.setBackgroundResource(R.drawable.bg_chip_upcoming);
                        binding.tvStatus.setTextColor(
                                ContextCompat.getColor(context, R.color.badge_upcoming_text));
                        binding.tvCheckedInTime.setVisibility(View.GONE);
                    }
                    binding.actionsRow.setVisibility(View.VISIBLE);
                    binding.btnDownloadReceipt.setVisibility(View.GONE);
                    break;
                case COMPLETED:
                    binding.tvStatus.setText(R.string.status_completed);
                    binding.tvStatus.setBackgroundResource(R.drawable.bg_chip_completed);
                    binding.tvStatus.setTextColor(
                            ContextCompat.getColor(context, R.color.badge_completed_text));
                    binding.tvCheckedInTime.setVisibility(View.GONE);
                    binding.actionsRow.setVisibility(View.GONE);
                    binding.btnDownloadReceipt.setVisibility(View.VISIBLE);
                    binding.btnDownloadReceipt.setOnClickListener(v ->
                            ReceiptActivity.start(context, appointment.getId()));
                    break;
                case CANCELLED:
                    binding.tvStatus.setText(R.string.status_cancelled);
                    binding.tvStatus.setBackgroundResource(R.drawable.bg_chip_cancelled);
                    binding.tvStatus.setTextColor(
                            ContextCompat.getColor(context, R.color.badge_cancelled_text));
                    binding.tvCheckedInTime.setVisibility(View.GONE);
                    binding.actionsRow.setVisibility(View.GONE);
                    binding.btnDownloadReceipt.setVisibility(View.GONE);
                    break;
            }

            binding.cardAppointment.setOnClickListener(v -> listener.onViewDetails(appointment));
            binding.btnRescheduleAppointment.setOnClickListener(v -> listener.onReschedule(appointment));
            binding.btnCancelAppointment.setOnClickListener(v -> listener.onCancel(appointment));
        }
    }
}
