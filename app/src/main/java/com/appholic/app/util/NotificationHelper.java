package com.appholic.app.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.appholic.app.R;
import com.appholic.app.model.Appointment;
import com.appholic.app.ui.auth.LoginActivity;

public final class NotificationHelper {

    private static final String CHANNEL_ID = "appholic_appointments";
    private static final String CHANNEL_NAME = "Appointment Updates";

    private NotificationHelper() {
    }

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Check-in confirmations, reminders, and visit updates");
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static void notifyCheckedIn(Context context, Appointment appointment) {
        String timeText = DateUtils.formatDateTime(appointment.getCheckedInAtMillis());
        String title = context.getString(R.string.notif_checked_in_title);
        String body = context.getString(
                R.string.notif_checked_in_body,
                appointment.getDoctor().getDoctorName(),
                appointment.getDoctor().getClinicName(),
                timeText
        );
        post(context, 1000 + appointment.getId(), title, body);
    }

    public static void notifyBookingConfirmed(Context context, Appointment appointment) {
        String title = context.getString(R.string.booking_success_title);
        String body = appointment.getDoctor().getDoctorName()
                + " · " + appointment.getFormattedDate()
                + " at " + appointment.getTime();
        post(context, 2000 + appointment.getId(), title, body);
    }

    public static void notifyClinicNewBooking(Context context, Appointment appointment) {
        String title = "New Patient Booking";
        String body = appointment.getPatientName()
                + " booked " + appointment.getDoctor().getDoctorName()
                + " on " + appointment.getFormattedDate()
                + " at " + appointment.getTime();
        post(context, 2500 + appointment.getId(), title, body);
    }

    public static void notifyVisitCompleted(Context context, Appointment appointment) {
        String title = context.getString(R.string.notif_completed_title);
        String body;
        if (appointment.hasReceipt()) {
            body = context.getString(
                    R.string.notif_completed_receipt_body,
                    appointment.getDoctor().getDoctorName(),
                    appointment.getReceiptNumber(),
                    String.format(java.util.Locale.US, "%.2f", appointment.getTotalFee())
            );
        } else {
            body = context.getString(
                    R.string.notif_completed_body,
                    appointment.getDoctor().getDoctorName(),
                    DateUtils.formatDateTime(appointment.getCompletedAtMillis())
            );
        }
        post(context, 3000 + appointment.getId(), title, body);
    }

    public static void notifyRescheduleApproved(Context context, Appointment appointment) {
        String title = context.getString(R.string.notif_reschedule_approved_title);
        String body = context.getString(
                R.string.notif_reschedule_approved_body,
                appointment.getDoctor().getDoctorName(),
                appointment.getFormattedFullDate(),
                appointment.getTime()
        );
        post(context, 4000 + appointment.getId(), title, body);
    }

    public static void notifyRescheduleDeclined(Context context, Appointment appointment) {
        String title = context.getString(R.string.notif_reschedule_declined_title);
        String body = context.getString(
                R.string.notif_reschedule_declined_body,
                appointment.getDoctor().getDoctorName(),
                appointment.getFormattedFullDate(),
                appointment.getTime()
        );
        post(context, 5000 + appointment.getId(), title, body);
    }

    public static void notifyScheduledReminder(Context context, int notificationId,
                                               String reminderLabel, String doctorName,
                                               String clinicName, String formattedDate,
                                               String time) {
        String title = context.getString(R.string.notif_reminder_title);
        String body = context.getString(
                R.string.notif_reminder_body,
                reminderLabel,
                doctorName,
                clinicName,
                formattedDate,
                time
        );
        post(context, notificationId, title, body);
    }

    private static void post(Context context, int notificationId, String title, String body) {
        ensureChannel(context);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Intent intent = new Intent(context, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stethoscope)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManagerCompat.from(context).notify(notificationId, builder.build());
    }
}
