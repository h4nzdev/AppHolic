package com.appholic.app.ui.clinic;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ItemClinicPatientBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.Patient;

import java.util.ArrayList;
import java.util.List;

public class ClinicPatientAdapter extends RecyclerView.Adapter<ClinicPatientAdapter.ViewHolder> {

    public interface OnPatientClickListener {
        void onPatientClick(Patient patient);
    }

    private final List<Patient> patients = new ArrayList<>();
    private final OnPatientClickListener listener;

    public ClinicPatientAdapter(OnPatientClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Patient> list) {
        patients.clear();
        patients.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemClinicPatientBinding binding = ItemClinicPatientBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(patients.get(position));
    }

    @Override
    public int getItemCount() {
        return patients.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemClinicPatientBinding binding;

        ViewHolder(ItemClinicPatientBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Patient patient) {
            MockDataRepository repo = MockDataRepository.getInstance();
            List<Appointment> visits = repo.getAppointmentsForPatient(patient.getId());
            int docCount = repo.getDocumentsForPatient(patient.getId()).size();

            int upcomingCount = 0;
            for (Appointment appt : visits) {
                if (appt.getStatus() == Appointment.Status.UPCOMING) {
                    upcomingCount++;
                }
            }

            binding.tvPatientAvatar.setText(patient.getInitials());
            binding.tvPatientName.setText(patient.getFullName());
            binding.tvPatientId.setText(patient.getId());

            String contact = patient.getEmail().isEmpty()
                    ? (patient.getPhone().isEmpty() ? "Registered patient" : patient.getPhone())
                    : patient.getEmail();
            binding.tvPatientContact.setText(contact);

            if (visits.isEmpty()) {
                binding.tvPatientVisitsValue.setText("No visits yet");
            } else if (upcomingCount > 0) {
                binding.tvPatientVisitsValue.setText(
                        visits.size() + " total · " + upcomingCount + " upcoming");
            } else {
                String word = visits.size() == 1 ? " visit" : " visits";
                binding.tvPatientVisitsValue.setText(visits.size() + word);
            }

            String docWord = docCount == 1 ? " record" : " records";
            binding.tvPatientDocsValue.setText(docCount + docWord);

            View.OnClickListener openDetail = v -> {
                if (listener != null) {
                    listener.onPatientClick(patient);
                }
            };
            binding.cardPatient.setOnClickListener(openDetail);
            binding.btnViewPatient.setOnClickListener(openDetail);
        }
    }
}
