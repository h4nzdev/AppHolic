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
import com.appholic.app.databinding.ActivityLoginBinding;
import com.appholic.app.ui.clinic.ClinicMainActivity;
import com.appholic.app.ui.main.MainActivity;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Resume active session if user is already signed in
        String activeRole = MockDataRepository.getInstance().getActiveSessionRole();
        if (MockDataRepository.ROLE_CLINIC.equals(activeRole)) {
            openClinicMain();
            return;
        } else if (MockDataRepository.ROLE_PATIENT.equals(activeRole)) {
            openMain();
            return;
        }

        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        clearErrorsOnEdit();

        binding.btnSignIn.setOnClickListener(v -> attemptSignIn());

        binding.tvRegisterLink.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        binding.etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptSignIn();
                return true;
            }
            return false;
        });
    }

    private void clearErrorsOnEdit() {
        TextWatcher clearEmail = new SimpleTextWatcher(() -> binding.tilEmail.setError(null));
        TextWatcher clearPassword = new SimpleTextWatcher(() -> binding.tilPassword.setError(null));
        binding.etEmail.addTextChangedListener(clearEmail);
        binding.etPassword.addTextChangedListener(clearPassword);
    }

    private void attemptSignIn() {
        String email = textOf(binding.etEmail.getText());
        String password = textOf(binding.etPassword.getText());

        boolean valid = true;
        if (email.isEmpty()) {
            binding.tilEmail.setError(getString(R.string.error_email_required));
            valid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError(getString(R.string.error_invalid_email));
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

        String role = MockDataRepository.getInstance().authenticate(email, password);
        if (MockDataRepository.ROLE_CLINIC.equals(role)) {
            openClinicMain();
        } else if (MockDataRepository.ROLE_PATIENT.equals(role)) {
            openMain();
        } else {
            binding.tilPassword.setError(getString(R.string.error_invalid_credentials));
        }
    }

    private void openMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void openClinicMain() {
        Intent intent = new Intent(this, ClinicMainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private static String textOf(Editable editable) {
        return editable == null ? "" : editable.toString().trim();
    }

    private static class SimpleTextWatcher implements TextWatcher {
        private final Runnable onChange;

        SimpleTextWatcher(Runnable onChange) {
            this.onChange = onChange;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            onChange.run();
        }

        @Override
        public void afterTextChanged(Editable s) {
        }
    }
}
