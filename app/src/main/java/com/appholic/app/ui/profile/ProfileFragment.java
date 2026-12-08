package com.appholic.app.ui.profile;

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
import com.appholic.app.databinding.FragmentProfileBinding;
import com.appholic.app.model.Patient;
import com.appholic.app.ui.auth.LoginActivity;
import com.appholic.app.util.ReminderScheduler;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Patient patient = MockDataRepository.getInstance().getCurrentPatient();
        renderProfileDetails(patient);

        binding.btnEditProfile.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), EditProfileActivity.class)));

        binding.btnViewDigitalCard.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), PatientCardActivity.class)));

        binding.btnMyDocuments.setOnClickListener(v -> {
            Patient p = MockDataRepository.getInstance().getCurrentPatient();
            com.appholic.app.ui.clinic.PatientDocumentsActivity.start(
                    requireContext(), p.getId(), p.getFullName(), true);
        });

        binding.switch24h.setChecked(patient.isReminder24Hours());
        binding.switch1h.setChecked(patient.isReminder1Hour());
        binding.switchFollowUp.setChecked(patient.isFollowUpNotifications());

        binding.switch24h.setOnCheckedChangeListener((buttonView, isChecked) -> {
            patient.setReminder24Hours(isChecked);
            MockDataRepository.getInstance().saveUsers();
            ReminderScheduler.rescheduleAllForCurrentPatient(requireContext());
            notifyPreferenceUpdated();
        });
        binding.switch1h.setOnCheckedChangeListener((buttonView, isChecked) -> {
            patient.setReminder1Hour(isChecked);
            MockDataRepository.getInstance().saveUsers();
            ReminderScheduler.rescheduleAllForCurrentPatient(requireContext());
            notifyPreferenceUpdated();
        });
        binding.switchFollowUp.setOnCheckedChangeListener((buttonView, isChecked) -> {
            patient.setFollowUpNotifications(isChecked);
            MockDataRepository.getInstance().saveUsers();
            notifyPreferenceUpdated();
        });

        binding.btnSignOut.setOnClickListener(v -> confirmSignOut());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            renderProfileDetails(MockDataRepository.getInstance().getCurrentPatient());
        }
    }

    private void renderProfileDetails(Patient patient) {
        binding.tvPatientAvatar.setText(patient.getInitials());
        binding.tvPatientName.setText(patient.getFullName());
        binding.tvPatientId.setText(getString(R.string.patient_id, patient.getId()));
        binding.tvPatientEmail.setText(patient.getEmail());
        binding.tvPatientPhone.setText(patient.getPhone());
    }

    private void notifyPreferenceUpdated() {
        if (binding != null) {
            Snackbar.make(binding.getRoot(),
                    R.string.preference_updated, Snackbar.LENGTH_SHORT).show();
        }
    }

    private void confirmSignOut() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.sign_out_title)
                .setMessage(R.string.sign_out_body)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.sign_out_confirm, (dialog, which) -> {
                    MockDataRepository.getInstance().signOut();
                    Intent intent = new Intent(requireContext(), LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    requireActivity().finish();
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
