package com.appholic.app.util;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.appholic.app.data.MockDataRepository;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.Patient;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Schedules and cancels local Android AlarmManager reminders (24h and 1h before)
 * for upcoming patient appointments based on their reminder preferences.
 */
public final class ReminderScheduler {

    private static final long ONE_HOUR_MS = 60L * 60L * 1000L;
    private static final long TWENTY_FOUR_HOURS_MS = 24L * ONE_HOUR_MS;

    private ReminderScheduler() {
    }

    public static void scheduleForAppointment(Context context, Appointment appointment, Patient patient) {
        if (appointment == null || appointment.getStatus() != Appointment.Status.UPCOMING) {
            return;
        }
        cancelForAppointment(context, appointment.getId());

        long appointmentTime = combineDateAndTime(appointment.getDateMillis(), appointment.getTime());
        long now = System.currentTimeMillis();

        if (patient == null || patient.isReminder24Hours()) {
            long trigger24h = appointmentTime - TWENTY_FOUR_HOURS_MS;
            if (trigger24h > now) {
                scheduleAlarm(context, appointment, requestCode24h(appointment.getId()),
                        "24 hours before", trigger24h);
            }
        }

        if (patient == null || patient.isReminder1Hour()) {
            long trigger1h = appointmentTime - ONE_HOUR_MS;
            if (trigger1h > now) {
                scheduleAlarm(context, appointment, requestCode1h(appointment.getId()),
                        "1 hour before", trigger1h);
            }
        }
    }

    public static void cancelForAppointment(Context context, int appointmentId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }
        Intent intent = new Intent(context, AppointmentReminderReceiver.class);
        PendingIntent pi24 = PendingIntent.getBroadcast(
                context, requestCode24h(appointmentId), intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pi24 != null) {
            alarmManager.cancel(pi24);
            pi24.cancel();
        }
        PendingIntent pi1 = PendingIntent.getBroadcast(
                context, requestCode1h(appointmentId), intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pi1 != null) {
            alarmManager.cancel(pi1);
            pi1.cancel();
        }
    }

    public static void rescheduleAllForCurrentPatient(Context context) {
        MockDataRepository repo = MockDataRepository.getInstance();
        Patient patient = repo.getCurrentPatient();
        List<Appointment> upcoming = repo.getAppointmentsByStatus(Appointment.Status.UPCOMING);
        for (Appointment appointment : upcoming) {
            scheduleForAppointment(context, appointment, patient);
        }
    }

    public static void sendImmediateReminder(Context context, Appointment appointment) {
        if (appointment == null) {
            return;
        }
        NotificationHelper.notifyScheduledReminder(
                context,
                6500 + appointment.getId(),
                "Upcoming visit",
                appointment.getDoctor().getDoctorName(),
                appointment.getDoctor().getClinicName(),
                appointment.getFormattedFullDate(),
                appointment.getTime()
        );
    }

    private static void scheduleAlarm(Context context, Appointment appointment,
                                      int requestCode, String label, long triggerAtMillis) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        Intent intent = new Intent(context, AppointmentReminderReceiver.class);
        intent.putExtra(AppointmentReminderReceiver.EXTRA_NOTIF_ID, requestCode);
        intent.putExtra(AppointmentReminderReceiver.EXTRA_REMINDER_LABEL, label);
        intent.putExtra(AppointmentReminderReceiver.EXTRA_DOCTOR_NAME,
                appointment.getDoctor().getDoctorName());
        intent.putExtra(AppointmentReminderReceiver.EXTRA_CLINIC_NAME,
                appointment.getDoctor().getClinicName());
        intent.putExtra(AppointmentReminderReceiver.EXTRA_FORMATTED_DATE,
                appointment.getFormattedFullDate());
        intent.putExtra(AppointmentReminderReceiver.EXTRA_TIME, appointment.getTime());

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        }
    }

    private static long combineDateAndTime(long dateMillis, String timeText) {
        Calendar dateCal = Calendar.getInstance();
        dateCal.setTimeInMillis(dateMillis);

        if (timeText != null && !timeText.trim().isEmpty()) {
            try {
                Date parsed = new SimpleDateFormat("hh:mm a", Locale.US).parse(timeText.trim());
                if (parsed != null) {
                    Calendar timeCal = Calendar.getInstance();
                    timeCal.setTime(parsed);
                    dateCal.set(Calendar.HOUR_OF_DAY, timeCal.get(Calendar.HOUR_OF_DAY));
                    dateCal.set(Calendar.MINUTE, timeCal.get(Calendar.MINUTE));
                    dateCal.set(Calendar.SECOND, 0);
                    dateCal.set(Calendar.MILLISECOND, 0);
                }
            } catch (ParseException ignored) {
            }
        }
        return dateCal.getTimeInMillis();
    }

    private static int requestCode24h(int appointmentId) {
        return 70000 + appointmentId;
    }

    private static int requestCode1h(int appointmentId) {
        return 80000 + appointmentId;
    }
}
