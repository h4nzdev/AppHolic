package com.appholic.app.ui.booking;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;

import androidx.appcompat.app.AppCompatActivity;

import com.appholic.app.databinding.ActivityBookingAuthBinding;
import com.google.android.material.snackbar.Snackbar;

public class BookingAuthActivity extends AppCompatActivity {

    public static final String EXTRA_DOCTOR_NAME = "extra_doctor_name";
    public static final String EXTRA_CLINIC_INFO = "extra_clinic_info";
    public static final String EXTRA_SCHEDULE = "extra_schedule";
    private static final String MOCK_OTP_CODE = "123456";

    private ActivityBookingAuthBinding binding;

    public static Intent createIntent(Context context, String doctorName,
                                      String clinicInfo, String schedule) {
        Intent intent = new Intent(context, BookingAuthActivity.class);
        intent.putExtra(EXTRA_DOCTOR_NAME, doctorName);
        intent.putExtra(EXTRA_CLINIC_INFO, clinicInfo);
        intent.putExtra(EXTRA_SCHEDULE, schedule);
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBookingAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        String doctor = getIntent().getStringExtra(EXTRA_DOCTOR_NAME);
        String clinic = getIntent().getStringExtra(EXTRA_CLINIC_INFO);
        String schedule = getIntent().getStringExtra(EXTRA_SCHEDULE);

        binding.tvAuthDoctor.setText(doctor == null ? "Appointment" : doctor);
        binding.tvAuthClinic.setText(clinic == null ? "" : clinic);
        binding.tvAuthSchedule.setText(schedule == null ? "" : schedule);

        binding.etAuthCode.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.tilAuthCode.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.btnVerifyBooking.setOnClickListener(v -> {
            String entered = binding.etAuthCode.getText() == null
                    ? "" : binding.etAuthCode.getText().toString().trim();
            if (!MOCK_OTP_CODE.equals(entered)) {
                binding.tilAuthCode.setError("Invalid code. Enter " + MOCK_OTP_CODE + " for testing.");
                return;
            }
            setResult(RESULT_OK);
            finish();
        });

        binding.btnResendCode.setOnClickListener(v ->
                Snackbar.make(binding.getRoot(),
                        "Mock verification code resent: " + MOCK_OTP_CODE,
                        Snackbar.LENGTH_SHORT).show());
    }
}
