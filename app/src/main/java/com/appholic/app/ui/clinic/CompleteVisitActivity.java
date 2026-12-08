package com.appholic.app.ui.clinic;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityCompleteVisitBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.DoctorClinic;
import com.appholic.app.util.DateUtils;
import com.appholic.app.util.NotificationHelper;
import com.appholic.app.util.ReminderScheduler;
import com.google.android.material.tabs.TabLayout;

import java.util.Locale;

public class CompleteVisitActivity extends AppCompatActivity {

    public static final String EXTRA_APPOINTMENT_ID = "extra_appointment_id";

    private ActivityCompleteVisitBinding binding;
    private Appointment appointment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCompleteVisitBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        int appointmentId = getIntent().getIntExtra(EXTRA_APPOINTMENT_ID, -1);
        appointment = MockDataRepository.getInstance().getAppointmentById(appointmentId);
        if (appointment == null) {
            finish();
            return;
        }

        binding.tvPatientAvatar.setText(appointment.getPatientInitials());
        binding.tvPatientName.setText(appointment.getPatientName());
        binding.tvVisitMeta.setText(appointment.getPatientId()
                + " · " + appointment.getFormattedDate()
                + " at " + appointment.getTime());
        binding.tvVisitReason.setText(getString(R.string.reason_prefix, appointment.getReason()));

        // Pre-fill consultation fee from the doctor's service fee
        double doctorFee = appointment.getDoctor().getServiceFee();
        binding.etConsultationFee.setText(String.format(Locale.US, "%.2f", doctorFee));

        binding.tabLayoutComplete.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showTab(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        binding.btnProceedToPayment.setOnClickListener(v -> {
            String diagnosis = textOf(binding.etDiagnosis.getText());
            if (diagnosis.isEmpty()) {
                binding.tilDiagnosis.setError(getString(R.string.error_diagnosis_required));
                return;
            }
            TabLayout.Tab paymentTab = binding.tabLayoutComplete.getTabAt(1);
            if (paymentTab != null) {
                paymentTab.select();
            }
        });

        TextWatcher feeWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateTotal();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
        binding.etConsultationFee.addTextChangedListener(feeWatcher);
        binding.etMedicationFee.addTextChangedListener(feeWatcher);
        binding.etAmountReceived.addTextChangedListener(feeWatcher);
        binding.etDiagnosis.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.tilDiagnosis.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.switchRecommendFollowUp.setOnCheckedChangeListener((btn, isChecked) ->
                binding.tilFollowUpReason.setVisibility(isChecked ? View.VISIBLE : View.GONE));

        binding.btnCompleteVisit.setOnClickListener(v -> submitVisitCompletion());
        showTab(0);
        updateTotal();
    }

    private void showTab(int position) {
        binding.tabClinicalContainer.setVisibility(position == 0 ? View.VISIBLE : View.GONE);
        binding.tabPaymentContainer.setVisibility(position == 1 ? View.VISIBLE : View.GONE);
    }

    private void updateTotal() {
        double total = parseAmount(binding.etConsultationFee.getText())
                + parseAmount(binding.etMedicationFee.getText());
        binding.tvTotalFee.setText(String.format(Locale.US, "PHP %.2f", total));

        String receivedRaw = textOf(binding.etAmountReceived.getText());
        if (!receivedRaw.isEmpty()) {
            double received = parseAmount(binding.etAmountReceived.getText());
            double change = Math.max(0.0, received - total);
            binding.tvChangeDue.setText(String.format(Locale.US, "Change: PHP %.2f", change));
            binding.tvChangeDue.setVisibility(View.VISIBLE);
        } else {
            binding.tvChangeDue.setVisibility(View.GONE);
        }
    }

    private void submitVisitCompletion() {
        String diagnosis = textOf(binding.etDiagnosis.getText());
        if (diagnosis.isEmpty()) {
            TabLayout.Tab clinicalTab = binding.tabLayoutComplete.getTabAt(0);
            if (clinicalTab != null) {
                clinicalTab.select();
            }
            binding.tilDiagnosis.setError(getString(R.string.error_diagnosis_required));
            return;
        }

        String prescription = textOf(binding.etPrescription.getText());
        String notes = textOf(binding.etClinicNotes.getText());
        double consultFee = parseAmount(binding.etConsultationFee.getText());
        double medFee = parseAmount(binding.etMedicationFee.getText());
        String paymentMethod = selectedPaymentMethod();

        MockDataRepository repo = MockDataRepository.getInstance();
        Appointment completed = repo.completeAppointment(
                appointment.getId(),
                diagnosis,
                prescription,
                notes,
                consultFee,
                medFee,
                paymentMethod
        );

        if (completed != null) {
            ReminderScheduler.cancelForAppointment(this, completed.getId());
            NotificationHelper.notifyVisitCompleted(this, completed);

            if (binding.switchRecommendFollowUp.isChecked()) {
                String followUpReason = textOf(binding.etFollowUpReason.getText());
                if (followUpReason.isEmpty()) {
                    followUpReason = "Follow-up after " + diagnosis;
                }
                DoctorClinic doctor = completed.getDoctor();
                repo.addFollowUp(
                        completed.getPatientId(),
                        doctor.getClinicName(),
                        doctor.getDoctorName(),
                        doctor.getSpecialty(),
                        DateUtils.addDays(DateUtils.todayMidnight(), 14),
                        followUpReason
                );
            }

            Toast.makeText(
                    this,
                    getString(R.string.clinic_visit_completed_snackbar, completed.getPatientName()),
                    Toast.LENGTH_SHORT
            ).show();
        }
        finish();
    }

    private String selectedPaymentMethod() {
        int checkedId = binding.chipGroupPayment.getCheckedChipId();
        if (checkedId == R.id.chipCard) {
            return getString(R.string.payment_card);
        } else if (checkedId == R.id.chipInsurance) {
            return getString(R.string.payment_insurance);
        }
        return getString(R.string.payment_cash);
    }

    private static String textOf(Editable editable) {
        return editable == null ? "" : editable.toString().trim();
    }

    private static double parseAmount(Editable editable) {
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
