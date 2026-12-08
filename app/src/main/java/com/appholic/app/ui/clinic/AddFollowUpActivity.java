package com.appholic.app.ui.clinic;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityAddFollowupBinding;
import com.appholic.app.model.ClinicStaff;
import com.appholic.app.util.DateUtils;

public class AddFollowUpActivity extends AppCompatActivity {

    public static final String EXTRA_PATIENT_ID = "extra_patient_id";
    public static final String EXTRA_PATIENT_NAME = "extra_patient_name";

    private ActivityAddFollowupBinding binding;
    private String patientId;
    private String patientName;

    public static void start(Context context, String patientId, String patientName) {
        Intent intent = new Intent(context, AddFollowUpActivity.class);
        intent.putExtra(EXTRA_PATIENT_ID, patientId);
        intent.putExtra(EXTRA_PATIENT_NAME, patientName);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddFollowupBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        patientId = getIntent().getStringExtra(EXTRA_PATIENT_ID);
        patientName = getIntent().getStringExtra(EXTRA_PATIENT_NAME);
        if (patientId == null) {
            finish();
            return;
        }

        binding.tvFollowUpPatient.setText("For " + (patientName == null ? "Patient" : patientName)
                + " (" + patientId + ")");

        binding.btnSaveFollowUp.setOnClickListener(v -> {
            String reason = binding.etFollowUpReason.getText() == null
                    ? "" : binding.etFollowUpReason.getText().toString().trim();
            if (reason.isEmpty()) {
                reason = "Routine follow-up check";
            }

            int days = 14;
            int checked = binding.chipGroupDays.getCheckedChipId();
            if (checked == R.id.chip7Days) {
                days = 7;
            } else if (checked == R.id.chip30Days) {
                days = 30;
            }

            MockDataRepository repo = MockDataRepository.getInstance();
            ClinicStaff staff = repo.getCurrentClinicStaff();
            repo.addFollowUp(
                    patientId,
                    staff.getClinicName(),
                    staff.getName(),
                    staff.getRole(),
                    DateUtils.addDays(DateUtils.todayMidnight(), days),
                    reason
            );
            Toast.makeText(this, "Follow-up saved for " + patientName, Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
