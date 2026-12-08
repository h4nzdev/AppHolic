package com.appholic.app.ui.clinic;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.ContextThemeWrapper;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityClinicAvailabilityBinding;
import com.appholic.app.ui.appointments.DateChipAdapter;
import com.appholic.app.util.DateUtils;
import com.google.android.material.chip.Chip;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ClinicAvailabilityActivity extends AppCompatActivity {

    public static final String EXTRA_DATE_MILLIS = "extra_date_millis";

    private ActivityClinicAvailabilityBinding binding;
    private DateChipAdapter dateChipAdapter;
    private long selectedDateMillis;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityClinicAvailabilityBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        long today = DateUtils.todayMidnight();
        selectedDateMillis = getIntent().getLongExtra(EXTRA_DATE_MILLIS, today);

        setupDateStrip(today);

        binding.btnChangeDate.setOnClickListener(v -> openDatePicker());
        binding.btnAddTime.setOnClickListener(v -> openTimePicker());
        binding.switchDateUnavailable.setOnCheckedChangeListener((btn, isChecked) -> {
            MockDataRepository.getInstance().setDateUnavailable(selectedDateMillis, isChecked);
            binding.slotsSectionContainer.setAlpha(isChecked ? 0.4f : 1.0f);
            binding.btnAddTime.setEnabled(!isChecked);
        });
        binding.btnDone.setOnClickListener(v -> {
            Toast.makeText(this, R.string.clinic_slots_updated, Toast.LENGTH_SHORT).show();
            finish();
        });

        renderSlots();
    }

    private void setupDateStrip(long today) {
        List<Long> dates = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            dates.add(DateUtils.addDays(today, i));
        }
        dateChipAdapter = new DateChipAdapter(
                dates,
                dateMillis -> {
                    selectedDateMillis = dateMillis;
                    dateChipAdapter.setSelectedDateMillis(selectedDateMillis);
                    renderSlots();
                },
                dateMillis -> MockDataRepository.getInstance().hasClinicAppointmentOnDate(dateMillis)
        );
        dateChipAdapter.setSelectedDateMillis(selectedDateMillis);
        binding.rvDates.setAdapter(dateChipAdapter);
    }

    private void openDatePicker() {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(selectedDateMillis);
        DatePickerDialog picker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    Calendar picked = Calendar.getInstance();
                    picked.set(year, month, dayOfMonth, 0, 0, 0);
                    picked.set(Calendar.MILLISECOND, 0);
                    selectedDateMillis = picked.getTimeInMillis();
                    dateChipAdapter.setSelectedDateMillis(selectedDateMillis);
                    renderSlots();
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        picker.getDatePicker().setMinDate(DateUtils.todayMidnight());
        picker.show();
    }

    private void openTimePicker() {
        TimePickerDialog timePicker = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    Calendar cal = Calendar.getInstance();
                    cal.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    cal.set(Calendar.MINUTE, minute);
                    String formatted = new SimpleDateFormat("hh:mm a", Locale.getDefault())
                            .format(cal.getTime())
                            .toUpperCase(Locale.getDefault());
                    MockDataRepository.getInstance().addCustomSlot(selectedDateMillis, formatted);
                    renderSlots();
                },
                9,
                0,
                false
        );
        timePicker.show();
    }

    private void renderSlots() {
        MockDataRepository repo = MockDataRepository.getInstance();
        binding.tvSelectedDate.setText(DateUtils.formatFullDate(selectedDateMillis));
        boolean unavailable = repo.isDateUnavailable(selectedDateMillis);
        binding.switchDateUnavailable.setChecked(unavailable);
        binding.slotsSectionContainer.setAlpha(unavailable ? 0.4f : 1.0f);
        binding.btnAddTime.setEnabled(!unavailable);
        binding.chipGroupSlots.removeAllViews();

        List<String> allSlots = repo.getAllTimeSlotsForDate(selectedDateMillis);
        for (String slot : allSlots) {
            Chip chip = (Chip) getLayoutInflater()
                    .inflate(R.layout.item_clinic_slot_chip, binding.chipGroupSlots, false);
            chip.setText(slot);
            chip.setChecked(!repo.isSlotBlocked(selectedDateMillis, slot));
            chip.setOnCheckedChangeListener((buttonView, isChecked) ->
                    repo.setSlotBlocked(selectedDateMillis, slot, !isChecked));
            binding.chipGroupSlots.addView(chip);
        }
    }
}
