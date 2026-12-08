package com.appholic.app.ui.booking;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.appholic.app.R;
import com.appholic.app.databinding.ItemDoctorBinding;
import com.appholic.app.model.DoctorClinic;

import java.util.ArrayList;
import java.util.List;

public class ClinicAdapter extends RecyclerView.Adapter<ClinicAdapter.ClinicViewHolder> {

    public interface OnClinicSelectedListener {
        void onClinicSelected(DoctorClinic clinic);
    }

    private final List<DoctorClinic> clinics = new ArrayList<>();
    private final OnClinicSelectedListener listener;
    private String selectedClinicName = null;

    public ClinicAdapter(OnClinicSelectedListener listener) {
        this.listener = listener;
    }

    public void submitList(List<DoctorClinic> list) {
        clinics.clear();
        clinics.addAll(list);
        notifyDataSetChanged();
    }

    public void setSelectedClinicName(String clinicName) {
        this.selectedClinicName = clinicName;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ClinicViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemDoctorBinding binding = ItemDoctorBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ClinicViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ClinicViewHolder holder, int position) {
        DoctorClinic clinic = clinics.get(position);
        boolean isSelected = selectedClinicName != null
                && selectedClinicName.equalsIgnoreCase(clinic.getClinicName());
        holder.bind(clinic, isSelected);
    }

    @Override
    public int getItemCount() {
        return clinics.size();
    }

    class ClinicViewHolder extends RecyclerView.ViewHolder {
        private final ItemDoctorBinding binding;

        ClinicViewHolder(ItemDoctorBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(DoctorClinic clinic, boolean isSelected) {
            Context context = binding.getRoot().getContext();
            String initials = clinic.getClinicName().length() >= 2
                    ? clinic.getClinicName().substring(0, 2).toUpperCase()
                    : "CL";
            binding.tvDoctorAvatar.setText(initials);
            binding.tvDoctorName.setText(clinic.getClinicName());
            binding.tvDoctorDetail.setText(clinic.getSpecialty());
            binding.tvDoctorLocation.setText(clinic.getLocation()
                    + " · From PHP "
                    + String.format(java.util.Locale.US, "%.2f", clinic.getServiceFee()));

            binding.ivSelected.setVisibility(isSelected ? View.VISIBLE : View.INVISIBLE);
            binding.cardDoctor.setStrokeColor(ContextCompat.getColor(
                    context, isSelected ? R.color.brand_teal : R.color.border_slate));
            binding.cardDoctor.setStrokeWidth(isSelected ? 4 : 2);

            binding.cardDoctor.setOnClickListener(v -> {
                selectedClinicName = clinic.getClinicName();
                notifyDataSetChanged();
                if (listener != null) {
                    listener.onClinicSelected(clinic);
                }
            });
        }
    }
}
