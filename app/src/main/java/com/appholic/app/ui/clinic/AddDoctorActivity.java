package com.appholic.app.ui.clinic;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityAddDoctorBinding;
import com.appholic.app.databinding.ItemDoctorBinding;
import com.appholic.app.model.ClinicStaff;
import com.appholic.app.model.DoctorClinic;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;
import java.util.Locale;

public class AddDoctorActivity extends AppCompatActivity {

    public static final String EXTRA_DOCTOR_ID = "extra_doctor_id";

    private ActivityAddDoctorBinding binding;
    private ClinicStaff staff;
    private int editDoctorId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddDoctorBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        staff = MockDataRepository.getInstance().getCurrentClinicStaff();
        editDoctorId = getIntent().getIntExtra(EXTRA_DOCTOR_ID, -1);

        if (editDoctorId != -1) {
            DoctorClinic existing = MockDataRepository.getInstance().getDoctorById(editDoctorId);
            if (existing != null) {
                binding.toolbar.setTitle("Edit Doctor Profile");
                binding.btnSaveDoctor.setText("Save Doctor Changes");
                binding.etDoctorName.setText(existing.getDoctorName());
                binding.etDoctorOccupation.setText(existing.getSpecialty());
                binding.etDoctorFee.setText(String.format(Locale.US, "%.2f", existing.getServiceFee()));
                binding.btnRemoveDoctor.setVisibility(View.VISIBLE);
                binding.btnRemoveDoctor.setOnClickListener(v -> confirmRemove(existing));
            } else {
                editDoctorId = -1;
                binding.etDoctorFee.setText(String.format(Locale.US, "%.2f", staff.getDefaultServiceFee()));
            }
        } else {
            binding.etDoctorFee.setText(String.format(Locale.US, "%.2f", staff.getDefaultServiceFee()));
        }

        TextWatcher previewWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.tilDoctorName.setError(null);
                binding.tilDoctorOccupation.setError(null);
                updatePreview();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };

        binding.etDoctorName.addTextChangedListener(previewWatcher);
        binding.etDoctorOccupation.addTextChangedListener(previewWatcher);
        binding.etDoctorFee.addTextChangedListener(previewWatcher);

        binding.btnSaveDoctor.setOnClickListener(v -> saveDoctor());

        updatePreview();
        renderClinicDoctors();
    }

    private void updatePreview() {
        String name = textOf(binding.etDoctorName.getText());
        String occupation = textOf(binding.etDoctorOccupation.getText());
        double fee = parseFee(binding.etDoctorFee.getText());

        String displayName = name.isEmpty()
                ? "Dr. New Physician"
                : (name.toLowerCase(Locale.getDefault()).startsWith("dr.") ? name : "Dr. " + name);
        binding.tvPreviewName.setText(displayName);
        binding.tvPreviewOccupation.setText(occupation.isEmpty() ? "Specialty / Occupation" : occupation);
        binding.tvPreviewClinicFee.setText(
                staff.getClinicName() + " · PHP " + String.format(Locale.US, "%.2f", fee));

        String[] parts = displayName.replace("Dr. ", "").trim().split("\\s+");
        StringBuilder initials = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty() && initials.length() < 2) {
                initials.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        binding.tvPreviewAvatar.setText(initials.length() == 0 ? "DR" : initials.toString());
    }

    private void saveDoctor() {
        String name = textOf(binding.etDoctorName.getText());
        String occupation = textOf(binding.etDoctorOccupation.getText());
        double fee = parseFee(binding.etDoctorFee.getText());

        boolean valid = true;
        if (name.isEmpty()) {
            binding.tilDoctorName.setError("Enter doctor's name");
            valid = false;
        }
        if (occupation.isEmpty()) {
            binding.tilDoctorOccupation.setError("Enter doctor's occupation / specialty");
            valid = false;
        }
        if (!valid) {
            return;
        }

        if (editDoctorId != -1) {
            DoctorClinic updated = MockDataRepository.getInstance()
                    .updateClinicDoctor(editDoctorId, name, occupation, fee);
            if (updated != null) {
                Toast.makeText(this,
                        updated.getDoctorName() + " updated.",
                        Toast.LENGTH_SHORT).show();
            }
        } else {
            DoctorClinic added = MockDataRepository.getInstance()
                    .addClinicDoctor(name, occupation, fee);
            Toast.makeText(this,
                    added.getDoctorName() + " added to " + staff.getClinicName() + ".",
                    Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    private void confirmRemove(DoctorClinic doctor) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Remove Doctor")
                .setMessage("Remove " + doctor.getDoctorName() + " from your clinic roster?")
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton("Remove", (dialog, which) -> {
                    if (MockDataRepository.getInstance().removeClinicDoctor(doctor.getId())) {
                        Toast.makeText(this,
                                doctor.getDoctorName() + " removed.",
                                Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .show();
    }

    private void renderClinicDoctors() {
        binding.clinicDoctorsContainer.removeAllViews();
        List<DoctorClinic> roster = MockDataRepository.getInstance()
                .getDoctorsByClinic(staff.getClinicName());
        LayoutInflater inflater = LayoutInflater.from(this);
        for (DoctorClinic doc : roster) {
            ItemDoctorBinding row = ItemDoctorBinding.inflate(
                    inflater, binding.clinicDoctorsContainer, false);
            row.tvDoctorAvatar.setText(doc.getInitials());
            row.tvDoctorAvatar.setBackgroundTintList(ColorStateList.valueOf(doc.getAvatarColor()));
            row.tvDoctorName.setText(doc.getDoctorName());
            row.tvDoctorDetail.setText(getString(
                    R.string.result_doctor_detail, doc.getSpecialty(), doc.getClinicName()));
            row.tvDoctorLocation.setText(doc.getLocation()
                    + " · PHP " + String.format(Locale.US, "%.2f", doc.getServiceFee()));
            row.ivSelected.setVisibility(View.GONE);
            binding.clinicDoctorsContainer.addView(row.getRoot());
        }
    }

    private static String textOf(Editable editable) {
        return editable == null ? "" : editable.toString().trim();
    }

    private static double parseFee(Editable editable) {
        String raw = textOf(editable);
        if (raw.isEmpty()) {
            return 0.0;
        }
        try {
            return Math.max(0.0, Double.parseDouble(raw));
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}
