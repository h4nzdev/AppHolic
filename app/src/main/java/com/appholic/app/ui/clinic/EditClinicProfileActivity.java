package com.appholic.app.ui.clinic;

import android.os.Bundle;
import android.text.Editable;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityEditClinicProfileBinding;
import com.appholic.app.model.ClinicStaff;

import java.util.Locale;

public class EditClinicProfileActivity extends AppCompatActivity {

    private ActivityEditClinicProfileBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditClinicProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        ClinicStaff staff = MockDataRepository.getInstance().getCurrentClinicStaff();
        binding.etClinicName.setText(staff.getClinicName());
        binding.etDoctorName.setText(staff.getName());
        binding.etOccupation.setText(staff.getRole());
        binding.etLocation.setText(staff.getLocation());
        binding.etServiceFee.setText(String.format(Locale.US, "%.2f", staff.getDefaultServiceFee()));

        binding.btnSaveClinicProfile.setOnClickListener(v -> save());
    }

    private void save() {
        String clinicName = textOf(binding.etClinicName.getText());
        String doctorName = textOf(binding.etDoctorName.getText());
        String occupation = textOf(binding.etOccupation.getText());
        String location = textOf(binding.etLocation.getText());
        String feeRaw = textOf(binding.etServiceFee.getText());

        boolean valid = true;
        if (clinicName.isEmpty()) {
            binding.tilClinicName.setError("Enter clinic name");
            valid = false;
        }
        if (doctorName.isEmpty()) {
            binding.tilDoctorName.setError("Enter doctor name");
            valid = false;
        }
        if (occupation.isEmpty()) {
            binding.tilOccupation.setError("Enter occupation / specialty");
            valid = false;
        }
        if (!valid) {
            return;
        }

        double fee = 500.0;
        try {
            fee = Math.max(0.0, Double.parseDouble(feeRaw));
        } catch (NumberFormatException ignored) {
        }

        MockDataRepository.getInstance().updateClinicProfile(
                clinicName, doctorName, occupation,
                location.isEmpty() ? "Main Branch" : location, fee);
        Toast.makeText(this, "Clinic profile updated.", Toast.LENGTH_SHORT).show();
        finish();
    }

    private static String textOf(Editable editable) {
        return editable == null ? "" : editable.toString().trim();
    }
}
