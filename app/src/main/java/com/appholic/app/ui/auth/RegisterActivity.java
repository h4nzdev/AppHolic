package com.appholic.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.inputmethod.EditorInfo;

import androidx.appcompat.app.AppCompatActivity;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityRegisterBinding;
import com.appholic.app.ui.main.MainActivity;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());
        binding.tvBackToLogin.setOnClickListener(v -> finish());
        binding.btnCreateAccount.setOnClickListener(v -> attemptRegister());

        binding.etFullName.addTextChangedListener(clearError(() -> binding.tilFullName.setError(null)));
        binding.etEmail.addTextChangedListener(clearError(() -> binding.tilEmail.setError(null)));
        binding.etPhone.addTextChangedListener(clearError(() -> binding.tilPhone.setError(null)));
        binding.etPassword.addTextChangedListener(clearError(() -> binding.tilPassword.setError(null)));

        binding.etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptRegister();
                return true;
            }
            return false;
        });
    }

    private void attemptRegister() {
        String fullName = textOf(binding.etFullName.getText());
        String email = textOf(binding.etEmail.getText());
        String phone = textOf(binding.etPhone.getText());
        String password = textOf(binding.etPassword.getText());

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

        if (password.isEmpty()) {
            binding.tilPassword.setError(getString(R.string.error_password_required));
            valid = false;
        } else if (password.length() < 6) {
            binding.tilPassword.setError(getString(R.string.error_password_short));
            valid = false;
        }

        if (!valid) {
            return;
        }

        if (!MockDataRepository.getInstance().registerPatient(fullName, email, phone, password)) {
            binding.tilEmail.setError(getString(R.string.error_email_exists));
            return;
        }
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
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
