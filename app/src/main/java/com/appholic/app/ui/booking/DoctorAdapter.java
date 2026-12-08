package com.appholic.app.ui.booking;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ItemDoctorBinding;
import com.appholic.app.model.DoctorClinic;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DoctorAdapter extends RecyclerView.Adapter<DoctorAdapter.DoctorViewHolder> {

    public interface OnDoctorSelectedListener {
        void onDoctorSelected(DoctorClinic doctor);
    }

    private final List<DoctorClinic> doctors = new ArrayList<>();
    private final OnDoctorSelectedListener listener;
    private int selectedDoctorId = -1;

    public DoctorAdapter(OnDoctorSelectedListener listener) {
        this.listener = listener;
    }

    public void submitList(List<DoctorClinic> list) {
        doctors.clear();
        doctors.addAll(list);
        notifyDataSetChanged();
    }

    public void setSelectedDoctorId(int doctorId) {
        this.selectedDoctorId = doctorId;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DoctorViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemDoctorBinding binding = ItemDoctorBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new DoctorViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull DoctorViewHolder holder, int position) {
        DoctorClinic doctor = doctors.get(position);
        holder.bind(doctor, doctor.getId() == selectedDoctorId);
    }

    @Override
    public int getItemCount() {
        return doctors.size();
    }

    class DoctorViewHolder extends RecyclerView.ViewHolder {
        private final ItemDoctorBinding binding;

        DoctorViewHolder(ItemDoctorBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(DoctorClinic doctor, boolean isSelected) {
            Context context = binding.getRoot().getContext();
            boolean isBusy = MockDataRepository.getInstance().isDoctorCurrentlyBusy(doctor.getId());

            binding.tvDoctorAvatar.setText(doctor.getInitials());
            binding.tvDoctorAvatar.setBackgroundTintList(
                    ColorStateList.valueOf(doctor.getAvatarColor()));
            binding.tvDoctorName.setText(doctor.getDoctorName());
            binding.tvDoctorDetail.setText(context.getString(
                    R.string.result_doctor_detail, doctor.getSpecialty(), doctor.getClinicName()));

            if (isBusy) {
                binding.tvDoctorLocation.setText("Currently in an appointment · Unavailable");
                binding.tvDoctorLocation.setTextColor(
                        ContextCompat.getColor(context, R.color.error_red));
                binding.cardDoctor.setAlpha(0.6f);
                binding.ivSelected.setVisibility(View.INVISIBLE);
                binding.cardDoctor.setStrokeColor(
                        ContextCompat.getColor(context, R.color.error_container));
                binding.cardDoctor.setStrokeWidth(2);
                binding.cardDoctor.setOnClickListener(v -> Snackbar.make(
                        v,
                        doctor.getDoctorName() + " is currently in an appointment and cannot be selected.",
                        Snackbar.LENGTH_SHORT).show());
            } else {
                binding.tvDoctorLocation.setText(doctor.getLocation()
                        + " · Service Fee: PHP "
                        + String.format(Locale.US, "%.2f", doctor.getServiceFee()));
                binding.tvDoctorLocation.setTextColor(
                        ContextCompat.getColor(context, R.color.text_secondary));
                binding.cardDoctor.setAlpha(1.0f);
                binding.ivSelected.setVisibility(isSelected ? View.VISIBLE : View.INVISIBLE);
                binding.cardDoctor.setStrokeColor(ContextCompat.getColor(
                        context, isSelected ? R.color.brand_teal : R.color.border_slate));
                binding.cardDoctor.setStrokeWidth(isSelected ? 4 : 2);

                binding.cardDoctor.setOnClickListener(v -> {
                    selectedDoctorId = doctor.getId();
                    notifyDataSetChanged();
                    if (listener != null) {
                        listener.onDoctorSelected(doctor);
                    }
                });
            }
        }
    }
}
