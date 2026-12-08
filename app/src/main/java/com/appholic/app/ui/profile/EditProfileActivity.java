package com.appholic.app.ui.profile;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityEditProfileBinding;
import com.appholic.app.model.Patient;

public class EditProfileActivity extends AppCompatActivity {

    private ActivityEditProfileBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        Patient patient = MockDataRepository.getInstance().getCurrentPatient();
        binding.etFullName.setText(patient.getFullName());
        binding.etEmail.setText(patient.getEmail());
        binding.etPhone.setText(patient.getPhone());

        binding.etFullName.addTextChangedListener(clearError(() -> binding.tilFullName.setError(null)));
        binding.etEmail.addTextChangedListener(clearError(() -> binding.tilEmail.setError(null)));
        binding.etPhone.addTextChangedListener(clearError(() -> binding.tilPhone.setError(null)));

        binding.btnSaveProfile.setOnClickListener(v -> saveChanges());
    }

    private void saveChanges() {
        String fullName = textOf(binding.etFullName.getText());
        String email = textOf(binding.etEmail.getText());
        String phone = textOf(binding.etPhone.getText());

        boolean valid = true;
        if (fullName.isEmpty()) {
            binding.tilFullName.setError(getString(R.string.error_name_required));
            valid = false;
        }
        if (email.isEmpty()) {
            binding.tilEmail.setError(getString(R.string.error_email_required));
            valid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError(getString(R.string.error_invalid_email));
            valid = false;
        }

        String digits = phone.replaceAll("\\D", "");
        if (phone.isEmpty()) {
            binding.tilPhone.setError(getString(R.string.error_phone_required));
            valid = false;
        } else if (digits.length() < 8) {
            binding.tilPhone.setError(getString(R.string.error_phone_invalid));
            valid = false;
        }

        if (!valid) {
            return;
        }

        if (!MockDataRepository.getInstance().updateCurrentPatient(fullName, email, phone)) {
            binding.tilEmail.setError(getString(R.string.error_email_exists));
            return;
        }

        Toast.makeText(this, "Profile updated.", Toast.LENGTH_SHORT).show();
        finish();
    }

    private static String textOf(Editable editable) {
        return editable == null ? "" : editable.toString().trim();
    }

    private static TextWatcher clearError(Runnable action) {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                action.run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
    }
}
