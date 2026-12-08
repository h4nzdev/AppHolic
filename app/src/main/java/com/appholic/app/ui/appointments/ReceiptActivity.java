package com.appholic.app.ui.appointments;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityReceiptBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.DoctorClinic;
import com.appholic.app.util.DateUtils;
import com.appholic.app.util.ReceiptPdfGenerator;
import com.google.android.material.snackbar.Snackbar;

import java.util.Locale;

public class ReceiptActivity extends AppCompatActivity {

    public static final String EXTRA_APPOINTMENT_ID = "extra_appointment_id";

    private ActivityReceiptBinding binding;
    private Appointment appointment;

    public static void start(Context context, int appointmentId) {
        Intent intent = new Intent(context, ReceiptActivity.class);
        intent.putExtra(EXTRA_APPOINTMENT_ID, appointmentId);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReceiptBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        int appointmentId = getIntent().getIntExtra(EXTRA_APPOINTMENT_ID, -1);
        appointment = MockDataRepository.getInstance().getAppointmentById(appointmentId);
        if (appointment == null) {
            finish();
            return;
        }

        renderReceipt();

        binding.btnDownloadPdf.setOnClickListener(v -> {
            String fileName = ReceiptPdfGenerator.generateAndSave(this, appointment);
            if (fileName != null) {
                Snackbar.make(binding.getRoot(),
                        getString(R.string.receipt_downloaded_msg, fileName),
                        Snackbar.LENGTH_LONG).show();
            } else {
                Snackbar.make(binding.getRoot(),
                        R.string.receipt_download_failed,
                        Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    private void renderReceipt() {
        DoctorClinic doctor = appointment.getDoctor();
        String receiptNo = appointment.getReceiptNumber().isEmpty()
                ? String.format(Locale.US, "RCP-%04d", appointment.getId())
                : appointment.getReceiptNumber();
        long completedAt = appointment.getCompletedAtMillis() > 0
                ? appointment.getCompletedAtMillis() : appointment.getDateMillis();

        binding.tvReceiptClinic.setText(doctor.getClinicName() + " · " + doctor.getLocation());
        binding.tvReceiptNumber.setText(
                "Receipt No: " + receiptNo + " · " + DateUtils.formatDateTime(completedAt));

        binding.tvReceiptPatient.setText(
                appointment.getPatientName() + " (" + appointment.getPatientId() + ")");
        binding.tvReceiptDoctor.setText(
                doctor.getDoctorName() + " · " + doctor.getSpecialty());
        binding.tvReceiptSchedule.setText(
                appointment.getFormattedFullDate() + " at " + appointment.getTime());

        String diagnosis = appointment.getDiagnosis().isEmpty()
                ? "General consultation" : appointment.getDiagnosis();
        binding.tvReceiptDiagnosis.setText("Diagnosis: " + diagnosis);

        if (!appointment.getPrescription().isEmpty()) {
            binding.tvReceiptPrescription.setText("Prescription: " + appointment.getPrescription());
            binding.tvReceiptPrescription.setVisibility(View.VISIBLE);
        } else {
            binding.tvReceiptPrescription.setVisibility(View.GONE);
        }

        if (!appointment.getClinicNotes().isEmpty()) {
            binding.tvReceiptNotes.setText("Notes: " + appointment.getClinicNotes());
            binding.tvReceiptNotes.setVisibility(View.VISIBLE);
        } else {
            binding.tvReceiptNotes.setVisibility(View.GONE);
        }

        binding.tvReceiptConsultFee.setText(
                String.format(Locale.US, "PHP %.2f", appointment.getConsultationFee()));
        binding.tvReceiptMedFee.setText(
                String.format(Locale.US, "PHP %.2f", appointment.getMedicationFee()));
        binding.tvReceiptTotal.setText(
                String.format(Locale.US, "PHP %.2f", appointment.getTotalFee()));
        binding.tvReceiptPaymentMethod.setText("Paid via " + appointment.getPaymentMethod());
    }
}
