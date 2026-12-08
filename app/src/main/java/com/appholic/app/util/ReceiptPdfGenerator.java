package com.appholic.app.util;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import com.appholic.app.model.Appointment;
import com.appholic.app.model.DoctorClinic;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Locale;

/**
 * Generates a clean clinical visit receipt PDF and saves it to the device Downloads folder.
 */
public final class ReceiptPdfGenerator {

    private ReceiptPdfGenerator() {
    }

    public static String generateAndSave(Context context, Appointment appointment) {
        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        Paint headerBg = new Paint();
        headerBg.setColor(Color.parseColor("#0F766E"));
        canvas.drawRect(0, 0, 595, 118, headerBg);

        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.WHITE);
        titlePaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        titlePaint.setTextSize(24f);
        canvas.drawText("AppHolic Clinic Receipt", 40, 52, titlePaint);

        Paint subHeaderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        subHeaderPaint.setColor(Color.parseColor("#A3FAEF"));
        subHeaderPaint.setTextSize(13f);
        DoctorClinic doctor = appointment.getDoctor();
        canvas.drawText(doctor.getClinicName() + " · " + doctor.getLocation(), 40, 78, subHeaderPaint);

        String receiptNo = appointment.getReceiptNumber().isEmpty()
                ? String.format(Locale.US, "RCP-%04d", appointment.getId())
                : appointment.getReceiptNumber();
        canvas.drawText("Receipt No: " + receiptNo, 40, 100, subHeaderPaint);

        Paint sectionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        sectionPaint.setColor(Color.parseColor("#0F766E"));
        sectionPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        sectionPaint.setTextSize(14f);

        Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bodyPaint.setColor(Color.parseColor("#1E293B"));
        bodyPaint.setTextSize(13f);

        Paint mutedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mutedPaint.setColor(Color.parseColor("#64748B"));
        mutedPaint.setTextSize(12f);

        Paint dividerPaint = new Paint();
        dividerPaint.setColor(Color.parseColor("#E2E8F0"));
        dividerPaint.setStrokeWidth(1.5f);

        int y = 156;
        canvas.drawText("VISIT DETAILS", 40, y, sectionPaint);
        y += 24;
        canvas.drawText("Patient: " + appointment.getPatientName()
                + " (" + appointment.getPatientId() + ")", 40, y, bodyPaint);
        y += 22;
        canvas.drawText("Doctor: " + doctor.getDoctorName()
                + " · " + doctor.getSpecialty(), 40, y, bodyPaint);
        y += 22;
        canvas.drawText("Appointment: " + appointment.getFormattedFullDate()
                + " at " + appointment.getTime(), 40, y, bodyPaint);
        y += 22;
        long completedAt = appointment.getCompletedAtMillis() > 0
                ? appointment.getCompletedAtMillis() : System.currentTimeMillis();
        canvas.drawText("Completed: " + DateUtils.formatDateTime(completedAt), 40, y, mutedPaint);

        y += 24;
        canvas.drawLine(40, y, 555, y, dividerPaint);
        y += 30;

        canvas.drawText("CLINICAL SUMMARY", 40, y, sectionPaint);
        y += 24;
        String diagnosis = appointment.getDiagnosis().isEmpty() ? "General consultation" : appointment.getDiagnosis();
        y = drawWrappedText(canvas, "Diagnosis: " + diagnosis, 40, y, 515, bodyPaint);
        if (!appointment.getPrescription().isEmpty()) {
            y += 6;
            y = drawWrappedText(canvas, "Prescription: " + appointment.getPrescription(), 40, y, 515, bodyPaint);
        }
        if (!appointment.getClinicNotes().isEmpty()) {
            y += 6;
            y = drawWrappedText(canvas, "Notes: " + appointment.getClinicNotes(), 40, y, 515, bodyPaint);
        }

        y += 20;
        canvas.drawLine(40, y, 555, y, dividerPaint);
        y += 30;

        canvas.drawText("BILLING SUMMARY", 40, y, sectionPaint);
        y += 26;

        canvas.drawText("Consultation Fee", 40, y, bodyPaint);
        canvas.drawText(String.format(Locale.US, "PHP %.2f", appointment.getConsultationFee()), 445, y, bodyPaint);
        y += 24;

        canvas.drawText("Medication / Lab Fee", 40, y, bodyPaint);
        canvas.drawText(String.format(Locale.US, "PHP %.2f", appointment.getMedicationFee()), 445, y, bodyPaint);
        y += 20;

        canvas.drawLine(40, y, 555, y, dividerPaint);
        y += 28;

        Paint totalPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        totalPaint.setColor(Color.parseColor("#0F766E"));
        totalPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        totalPaint.setTextSize(16f);
        canvas.drawText("Total Paid (" + appointment.getPaymentMethod() + ")", 40, y, totalPaint);
        canvas.drawText(String.format(Locale.US, "PHP %.2f", appointment.getTotalFee()), 435, y, totalPaint);

        canvas.drawText("Thank you for choosing AppHolic Clinic Care.", 40, 790, mutedPaint);

        document.finishPage(page);

        String fileName = "AppHolic_Receipt_" + receiptNo + ".pdf";
        boolean saved = savePdfToDownloads(context, document, fileName);
        document.close();
        return saved ? fileName : null;
    }

    private static int drawWrappedText(Canvas canvas, String text, int x, int startY, int maxWidth, Paint paint) {
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        int y = startY;
        for (String word : words) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (paint.measureText(candidate) > maxWidth && line.length() > 0) {
                canvas.drawText(line.toString(), x, y, paint);
                y += 20;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) {
            canvas.drawText(line.toString(), x, y, paint);
            y += 20;
        }
        return y;
    }

    private static boolean savePdfToDownloads(Context context, PdfDocument document, String fileName) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
            values.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

            Uri uri = context.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                return false;
            }
            try (OutputStream out = context.getContentResolver().openOutputStream(uri)) {
                if (out == null) {
                    return false;
                }
                document.writeTo(out);
                return true;
            } catch (IOException e) {
                return false;
            }
        } else {
            File dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            if (dir == null) {
                return false;
            }
            File file = new File(dir, fileName);
            try (FileOutputStream out = new FileOutputStream(file)) {
                document.writeTo(out);
                return true;
            } catch (IOException e) {
                return false;
            }
        }
    }
}
