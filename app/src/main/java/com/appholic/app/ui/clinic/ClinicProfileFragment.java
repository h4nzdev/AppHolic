package com.appholic.app.ui.clinic;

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
import com.appholic.app.databinding.FragmentClinicProfileBinding;
import com.appholic.app.model.ClinicStaff;
import com.appholic.app.ui.auth.LoginActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

public class ClinicProfileFragment extends Fragment {

    private FragmentClinicProfileBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentClinicProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ClinicStaff staff = MockDataRepository.getInstance().getCurrentClinicStaff();
        renderStaff(staff);

        binding.btnManageDoctors.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ManageDoctorsActivity.class)));

        binding.btnEditClinicProfile.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), EditClinicProfileActivity.class)));

        binding.switchAutoReminders.setChecked(staff.isAutoReminders());
        binding.switchSameDay.setChecked(staff.isSameDayBooking());
        binding.switchAllowReschedule.setChecked(staff.isAllowReschedule());

        binding.switchAutoReminders.setOnCheckedChangeListener((b, checked) -> {
            staff.setAutoReminders(checked);
            MockDataRepository.getInstance().saveUsers();
            notifyUpdated();
        });
        binding.switchSameDay.setOnCheckedChangeListener((b, checked) -> {
            staff.setSameDayBooking(checked);
            MockDataRepository.getInstance().saveUsers();
            notifyUpdated();
        });
        binding.switchAllowReschedule.setOnCheckedChangeListener((b, checked) -> {
            staff.setAllowReschedule(checked);
            MockDataRepository.getInstance().saveUsers();
            notifyUpdated();
        });

        binding.btnClinicSignOut.setOnClickListener(v ->
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.sign_out_title)
                        .setMessage(R.string.sign_out_body)
                        .setNegativeButton(R.string.action_cancel, null)
                        .setPositiveButton(R.string.sign_out_confirm, (d, w) -> {
                            MockDataRepository.getInstance().signOut();
                            Intent intent = new Intent(requireContext(), LoginActivity.class);
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                            requireActivity().finish();
                        })
                        .show());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            renderStaff(MockDataRepository.getInstance().getCurrentClinicStaff());
        }
    }

    private void renderStaff(ClinicStaff staff) {
        binding.tvStaffAvatar.setText(staff.getInitials());
        binding.tvStaffName.setText(staff.getName());
        binding.tvStaffRole.setText(staff.getRole());
        binding.tvClinicInfo.setText(
                getString(R.string.result_doctor_detail, staff.getClinicName(), staff.getLocation())
                        + " · PHP " + String.format(java.util.Locale.US, "%.2f", staff.getDefaultServiceFee()));
    }

    private void notifyUpdated() {
        if (binding != null) {
            Snackbar.make(binding.getRoot(),
                    R.string.preference_updated, Snackbar.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
