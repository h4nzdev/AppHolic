package com.appholic.app.util;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AppointmentReminderReceiver extends BroadcastReceiver {

    public static final String EXTRA_NOTIF_ID = "extra_notif_id";
    public static final String EXTRA_REMINDER_LABEL = "extra_reminder_label";
    public static final String EXTRA_DOCTOR_NAME = "extra_doctor_name";
    public static final String EXTRA_CLINIC_NAME = "extra_clinic_name";
    public static final String EXTRA_FORMATTED_DATE = "extra_formatted_date";
    public static final String EXTRA_TIME = "extra_time";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        int notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 6000);
        String label = intent.getStringExtra(EXTRA_REMINDER_LABEL);
        String doctor = intent.getStringExtra(EXTRA_DOCTOR_NAME);
        String clinic = intent.getStringExtra(EXTRA_CLINIC_NAME);
        String date = intent.getStringExtra(EXTRA_FORMATTED_DATE);
        String time = intent.getStringExtra(EXTRA_TIME);

        NotificationHelper.notifyScheduledReminder(
                context,
                notifId,
                label == null ? "Upcoming" : label,
                doctor == null ? "Your doctor" : doctor,
                clinic == null ? "Clinic" : clinic,
                date == null ? "" : date,
                time == null ? "" : time
        );
    }
}
