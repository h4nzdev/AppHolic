package com.appholic.app.ui.appointments;

import android.content.Context;
import android.view.LayoutInflater;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.appholic.app.R;
import com.appholic.app.databinding.DialogBookingTimelineBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.DoctorClinic;
import com.appholic.app.util.DateUtils;
import com.appholic.app.util.ReceiptPdfGenerator;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Locale;

public final class BookingTimelineDialog {

    private BookingTimelineDialog() {
    }

    public static void show(Context context, Appointment appointment) {
        if (context == null || appointment == null) {
            return;
        }
        AppointmentDetailActivity.start(context, appointment.getId());
    }

    public static void showReceiptDialog(Context context, Appointment appointment) {
        DoctorClinic doctor = appointment.getDoctor();
        String receiptNo = appointment.getReceiptNumber().isEmpty()
                ? String.format(Locale.US, "RCP-%04d", appointment.getId())
                : appointment.getReceiptNumber();

        StringBuilder body = new StringBuilder();
        body.append(doctor.getClinicName()).append("\n")
                .append(doctor.getDoctorName()).append(" · ").append(doctor.getSpecialty()).append("\n\n")
                .append("Patient: ").append(appointment.getPatientName())
                .append(" (").append(appointment.getPatientId()).append(")\n")
                .append("Visit: ").append(appointment.getFormattedFullDate())
                .append(" at ").append(appointment.getTime()).append("\n");

        if (!appointment.getDiagnosis().isEmpty()) {
            body.append("\nDiagnosis: ").append(appointment.getDiagnosis());
        }
        if (!appointment.getPrescription().isEmpty()) {
            body.append("\nPrescription: ").append(appointment.getPrescription());
        }
        if (!appointment.getClinicNotes().isEmpty()) {
            body.append("\nNotes: ").append(appointment.getClinicNotes());
        }

        body.append(String.format(Locale.US,
                "\n\nConsultation Fee: PHP %.2f\nMedication / Lab Fee: PHP %.2f\nTotal Paid (%s): PHP %.2f",
                appointment.getConsultationFee(),
                appointment.getMedicationFee(),
                appointment.getPaymentMethod(),
                appointment.getTotalFee()));

        new MaterialAlertDialogBuilder(context)
                .setTitle(context.getString(R.string.receipt_dialog_title, receiptNo))
                .setMessage(body.toString())
                .setNegativeButton(R.string.action_close, null)
                .setPositiveButton(R.string.action_download_receipt_pdf, (d, w) ->
                        downloadReceipt(context, appointment))
                .show();
    }

    public static void downloadReceipt(Context context, Appointment appointment) {
        String fileName = ReceiptPdfGenerator.generateAndSave(context, appointment);
        if (fileName != null) {
            Toast.makeText(context,
                    context.getString(R.string.receipt_downloaded_msg, fileName),
                    Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(context, R.string.receipt_download_failed, Toast.LENGTH_SHORT).show();
        }
    }
}
