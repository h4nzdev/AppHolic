package com.appholic.app.ui.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityNotificationsBinding;
import com.appholic.app.databinding.ItemReminderBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.ui.appointments.BookingTimelineDialog;
import com.appholic.app.util.ReminderScheduler;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

public class NotificationsActivity extends AppCompatActivity {

    private ActivityNotificationsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNotificationsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderNotifications();
    }

    private void renderNotifications() {
        MockDataRepository repo = MockDataRepository.getInstance();
        List<MockDataRepository.ReminderAlert> alerts = repo.getReminderAlerts();
        Appointment upcoming = repo.getUpcomingAppointment();

        binding.notificationsContainer.removeAllViews();
        if (alerts.isEmpty()) {
            binding.emptyNotificationsState.setVisibility(View.VISIBLE);
            binding.notificationsContainer.setVisibility(View.GONE);
        } else {
            binding.emptyNotificationsState.setVisibility(View.GONE);
            binding.notificationsContainer.setVisibility(View.VISIBLE);

            LayoutInflater inflater = LayoutInflater.from(this);
            for (MockDataRepository.ReminderAlert alert : alerts) {
                ItemReminderBinding row = ItemReminderBinding.inflate(
                        inflater, binding.notificationsContainer, false);
                row.tvReminderTitle.setText(alert.getTitle());
                row.tvReminderDetail.setText(alert.getDetail());
                if (upcoming != null) {
                    row.getRoot().setOnClickListener(v ->
                            BookingTimelineDialog.show(this, upcoming));
                }
                binding.notificationsContainer.addView(row.getRoot());
            }
        }

        if (upcoming != null) {
            binding.btnTestReminder.setVisibility(View.VISIBLE);
            binding.btnTestReminder.setOnClickListener(v -> {
                ReminderScheduler.sendImmediateReminder(this, upcoming);
                Snackbar.make(binding.getRoot(),
                        R.string.test_reminder_sent, Snackbar.LENGTH_SHORT).show();
            });
        } else {
            binding.btnTestReminder.setVisibility(View.GONE);
        }
    }
}
