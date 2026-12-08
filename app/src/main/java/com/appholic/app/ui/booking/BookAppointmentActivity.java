package com.appholic.app.ui.booking;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityBookAppointmentBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.DoctorClinic;
import com.appholic.app.model.FollowUpItem;
import com.appholic.app.util.DateUtils;
import com.appholic.app.util.NotificationHelper;
import com.appholic.app.util.ReminderScheduler;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class BookAppointmentActivity extends AppCompatActivity {

    public static final String EXTRA_APPOINTMENT_ID = "extra_appointment_id";
    public static final String EXTRA_FOLLOW_UP_ID = "extra_follow_up_id";

    private static final String MOCK_OTP_CODE = "123456";

    private ActivityBookAppointmentBinding binding;
    private ClinicAdapter clinicAdapter;
    private DoctorAdapter doctorAdapter;
    private final Calendar displayedMonth = Calendar.getInstance();

    private final List<MaterialButton> slotButtons = new ArrayList<>();
    private DoctorClinic selectedClinic;
    private DoctorClinic selectedDoctor;
    private long selectedDateMillis = -1L;
    private String selectedTime;
    private int rescheduleAppointmentId = -1;
    private int followUpId = -1;
    private int currentStep = 1; // 1=Clinic, 2=Doctor, 3=Date, 4=Time, 5=Message, 6=Review

    private final ActivityResultLauncher<Intent> bookingAuthLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    finalizeNewBooking();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBookAppointmentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> handleBackPress());

        MockDataRepository repo = MockDataRepository.getInstance();
        rescheduleAppointmentId = getIntent().getIntExtra(EXTRA_APPOINTMENT_ID, -1);
        followUpId = getIntent().getIntExtra(EXTRA_FOLLOW_UP_ID, -1);

        setupClinics(repo);
        setupDoctors();
        setupDates(repo);
        applyInitialMode(repo);

        binding.btnPrevStep.setOnClickListener(v -> {
            if (currentStep > 1) {
                currentStep--;
                renderWizardStep();
            }
        });

        binding.btnConfirm.setOnClickListener(v -> {
            if (rescheduleAppointmentId != -1) {
                confirmReschedule();
            } else {
                handleWizardNext();
            }
        });
    }

    private void handleBackPress() {
        if (rescheduleAppointmentId == -1 && currentStep > 1) {
            currentStep--;
            renderWizardStep();
        } else {
            finish();
        }
    }

    private void setupClinics(MockDataRepository repo) {
        clinicAdapter = new ClinicAdapter(clinic -> {
            selectedClinic = clinic;
            List<DoctorClinic> clinicDoctors = repo.getDoctorsByClinic(clinic.getClinicName());
            doctorAdapter.submitList(clinicDoctors);
            if (!clinicDoctors.isEmpty()) {
                selectedDoctor = clinicDoctors.get(0);
                doctorAdapter.setSelectedDoctorId(selectedDoctor.getId());
            } else {
                selectedDoctor = null;
            }
        });
        binding.rvClinics.setAdapter(clinicAdapter);

        List<DoctorClinic> allClinics = repo.getDistinctClinics();
        clinicAdapter.submitList(allClinics);

        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String needle = s == null ? "" : s.toString().trim().toLowerCase(Locale.getDefault());
                List<DoctorClinic> matches = new ArrayList<>();
                for (DoctorClinic c : allClinics) {
                    if (needle.isEmpty()
                            || c.getClinicName().toLowerCase(Locale.getDefault()).contains(needle)
                            || c.getLocation().toLowerCase(Locale.getDefault()).contains(needle)
                            || c.getSpecialty().toLowerCase(Locale.getDefault()).contains(needle)) {
                        matches.add(c);
                    }
                }
                clinicAdapter.submitList(matches);
                binding.tvSearchEmpty.setVisibility(matches.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void setupDoctors() {
        doctorAdapter = new DoctorAdapter(doctor -> selectedDoctor = doctor);
        binding.rvDoctors.setAdapter(doctorAdapter);
    }

    private void setupDates(MockDataRepository repo) {
        displayedMonth.set(Calendar.DAY_OF_MONTH, 1);

        long today = DateUtils.todayMidnight();
        for (int i = 0; i < 30; i++) {
            long d = DateUtils.addDays(today, i);
            if (repo.hasAnyAvailableSlot(d)) {
                selectedDateMillis = d;
                break;
            }
        }

        binding.btnPrevMonth.setOnClickListener(v -> {
            displayedMonth.add(Calendar.MONTH, -1);
            renderCalendar(repo);
        });
        binding.btnNextMonth.setOnClickListener(v -> {
            displayedMonth.add(Calendar.MONTH, 1);
            renderCalendar(repo);
        });

        renderCalendar(repo);
    }

    private void renderCalendar(MockDataRepository repo) {
        String monthTitle = new SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                .format(displayedMonth.getTime())
                .toUpperCase(Locale.getDefault());
        binding.tvCalendarMonth.setText(monthTitle);

        binding.calendarGrid.removeAllViews();

        long todayMillis = DateUtils.todayMidnight();

        Calendar cal = (Calendar) displayedMonth.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
        int leadingBlanks = (dayOfWeek == Calendar.SUNDAY) ? 6 : (dayOfWeek - Calendar.MONDAY);
        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        float density = getResources().getDisplayMetrics().density;
        int cellHeightPx = (int) (44 * density);
        int tileMarginPx = (int) (3 * density);

        for (int i = 0; i < leadingBlanks; i++) {
            View empty = new View(this);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = cellHeightPx;
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            empty.setLayoutParams(params);
            binding.calendarGrid.addView(empty);
        }

        int white = ContextCompat.getColor(this, R.color.white);
        int tealDark = ContextCompat.getColor(this, R.color.brand_teal_dark);
        int textPrimary = ContextCompat.getColor(this, R.color.text_primary);
        int textSecondary = ContextCompat.getColor(this, R.color.text_secondary);

        for (int day = 1; day <= daysInMonth; day++) {
            cal.set(Calendar.DAY_OF_MONTH, day);
            final long cellMillis = cal.getTimeInMillis();
            boolean isPast = cellMillis < todayMillis;
            int docId = selectedDoctor != null ? selectedDoctor.getId() : -1;
            boolean hasSlots = !isPast
                    && repo.hasAnyAvailableSlotForBooking(cellMillis, docId, rescheduleAppointmentId);
            boolean isSelected = hasSlots && selectedDateMillis != -1L
                    && DateUtils.isSameDay(cellMillis, selectedDateMillis);
            boolean isToday = DateUtils.isSameDay(cellMillis, todayMillis);

            FrameLayout cell = new FrameLayout(this);
            GridLayout.LayoutParams cellParams = new GridLayout.LayoutParams();
            cellParams.width = 0;
            cellParams.height = cellHeightPx;
            cellParams.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            cellParams.setMargins(tileMarginPx, tileMarginPx, tileMarginPx, tileMarginPx);
            cell.setLayoutParams(cellParams);

            TextView tvDay = new TextView(this);
            FrameLayout.LayoutParams tvParams = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            tvDay.setLayoutParams(tvParams);
            tvDay.setGravity(Gravity.CENTER);
            tvDay.setText(String.valueOf(day));
            tvDay.setTextSize(13f);

            if (!hasSlots) {
                tvDay.setBackgroundResource(R.drawable.bg_calendar_day_default);
                tvDay.setTextColor(textSecondary);
                tvDay.setAlpha(0.35f);
                tvDay.setTypeface(null, Typeface.NORMAL);
            } else if (isSelected) {
                tvDay.setBackgroundResource(R.drawable.bg_calendar_day_teal);
                tvDay.setTextColor(white);
                tvDay.setAlpha(1.0f);
                tvDay.setTypeface(null, Typeface.BOLD);
            } else if (isToday) {
                tvDay.setBackgroundResource(R.drawable.bg_calendar_day_today);
                tvDay.setTextColor(tealDark);
                tvDay.setAlpha(1.0f);
                tvDay.setTypeface(null, Typeface.BOLD);
            } else {
                tvDay.setBackgroundResource(R.drawable.bg_calendar_day_default);
                tvDay.setTextColor(textPrimary);
                tvDay.setAlpha(1.0f);
                tvDay.setTypeface(null, Typeface.NORMAL);
            }

            if (hasSlots) {
                cell.setOnClickListener(v -> {
                    selectedDateMillis = cellMillis;
                    int activeDocId = selectedDoctor != null ? selectedDoctor.getId() : -1;
                    if (selectedTime != null
                            && repo.isSlotUnavailableForBooking(
                                    selectedDateMillis, selectedTime, activeDocId, rescheduleAppointmentId)) {
                        selectedTime = null;
                    }
                    binding.tvNoDateAvailable.setVisibility(View.GONE);
                    renderCalendar(repo);
                    setupTimeSlots(repo);
                    updateSlotStyles();
                });
            }

            cell.addView(tvDay);
            binding.calendarGrid.addView(cell);
        }
    }

    private void setupTimeSlots(MockDataRepository repo) {
        if (selectedDateMillis == -1L) {
            binding.gridTimeSlots.removeAllViews();
            slotButtons.clear();
            return;
        }
        List<String> slots = repo.getAllTimeSlotsForDate(selectedDateMillis);
        int marginPx = (int) (4 * getResources().getDisplayMetrics().density);

        binding.gridTimeSlots.removeAllViews();
        slotButtons.clear();

        for (String slot : slots) {
            MaterialButton btn = (MaterialButton) getLayoutInflater()
                    .inflate(R.layout.item_time_slot, binding.gridTimeSlots, false);
            btn.setText(slot);
            btn.setTag(slot);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(marginPx, marginPx, marginPx, marginPx);
            btn.setLayoutParams(params);

            btn.setOnClickListener(v -> {
                selectedTime = slot;
                binding.tvTimeError.setVisibility(View.GONE);
                updateSlotStyles();
            });

            slotButtons.add(btn);
            binding.gridTimeSlots.addView(btn);
        }
    }

    private void updateSlotStyles() {
        int teal = ContextCompat.getColor(this, R.color.brand_teal);
        int white = ContextCompat.getColor(this, R.color.white);
        int surface = ContextCompat.getColor(this, R.color.surface_card);
        int blockedBg = ContextCompat.getColor(this, R.color.badge_cancelled_bg);
        int border = ContextCompat.getColor(this, R.color.border_slate);
        int primaryText = ContextCompat.getColor(this, R.color.text_primary);
        int mutedText = ContextCompat.getColor(this, R.color.text_secondary);
        MockDataRepository repo = MockDataRepository.getInstance();

        int activeDocId = selectedDoctor != null ? selectedDoctor.getId() : -1;
        for (MaterialButton btn : slotButtons) {
            String slot = String.valueOf(btn.getTag());
            boolean isBooked = selectedDateMillis != -1L
                    && repo.isSlotAlreadyBooked(selectedDateMillis, slot, activeDocId, rescheduleAppointmentId);
            boolean isBlocked = selectedDateMillis == -1L
                    || repo.isSlotUnavailableForBooking(selectedDateMillis, slot, activeDocId, rescheduleAppointmentId);
            boolean isSelected = !isBlocked && selectedTime != null && selectedTime.equals(slot);
            btn.setText(isBooked ? slot + "\nBooked" : slot);
            btn.setEnabled(!isBlocked);
            btn.setAlpha(isBlocked ? 0.50f : 1.0f);
            if (isBlocked) {
                btn.setBackgroundTintList(ColorStateList.valueOf(blockedBg));
                btn.setStrokeColor(ColorStateList.valueOf(border));
                btn.setTextColor(mutedText);
            } else if (isSelected) {
                btn.setBackgroundTintList(ColorStateList.valueOf(teal));
                btn.setStrokeColor(ColorStateList.valueOf(teal));
                btn.setTextColor(white);
            } else {
                btn.setBackgroundTintList(ColorStateList.valueOf(surface));
                btn.setStrokeColor(ColorStateList.valueOf(border));
                btn.setTextColor(primaryText);
            }
        }
    }

    private void applyInitialMode(MockDataRepository repo) {
        if (rescheduleAppointmentId != -1) {
            Appointment existing = repo.getAppointmentById(rescheduleAppointmentId);
            if (existing != null) {
                binding.toolbar.setTitle(R.string.title_reschedule);
                binding.wizardHeader.setVisibility(View.GONE);
                binding.btnPrevStep.setVisibility(View.GONE);
                binding.btnConfirm.setText(R.string.action_confirm_reschedule);

                selectedDoctor = existing.getDoctor();
                selectedClinic = existing.getDoctor();

                binding.cardLockedDoctor.setVisibility(View.VISIBLE);
                binding.tvLockedDoctorAvatar.setText(selectedDoctor.getInitials());
                binding.tvLockedDoctorAvatar.setBackgroundTintList(
                        ColorStateList.valueOf(selectedDoctor.getAvatarColor()));
                binding.tvLockedDoctorName.setText(selectedDoctor.getDoctorName());
                binding.tvLockedDoctorClinic.setText(getString(
                        R.string.result_doctor_detail,
                        selectedDoctor.getSpecialty(),
                        selectedDoctor.getClinicName()));

                binding.step1Clinic.setVisibility(View.GONE);
                binding.step2Doctor.setVisibility(View.GONE);
                binding.step3Date.setVisibility(View.VISIBLE);
                binding.step4Time.setVisibility(View.VISIBLE);
                binding.step5Message.setVisibility(View.GONE);
                binding.step6Review.setVisibility(View.GONE);

                long initialDate = existing.isPendingReschedule()
                        ? existing.getRequestedDateMillis()
                        : existing.getDateMillis();
                if (repo.hasAnyAvailableSlot(initialDate)) {
                    selectedDateMillis = initialDate;
                    displayedMonth.setTimeInMillis(initialDate);
                    displayedMonth.set(Calendar.DAY_OF_MONTH, 1);
                }
                renderCalendar(repo);
                setupTimeSlots(repo);
                selectedTime = existing.isPendingReschedule()
                        ? existing.getRequestedTime()
                        : existing.getTime();
                updateSlotStyles();
                return;
            }
        }

        // Pre-fill follow-up if coming from Health Journey
        if (followUpId != -1) {
            FollowUpItem followUp = repo.getFollowUpById(followUpId);
            if (followUp != null) {
                for (DoctorClinic doctor : repo.getDoctors()) {
                    if (doctor.getDoctorName().equalsIgnoreCase(followUp.getDoctorName())) {
                        selectedClinic = doctor;
                        selectedDoctor = doctor;
                        clinicAdapter.setSelectedClinicName(doctor.getClinicName());
                        doctorAdapter.submitList(repo.getDoctorsByClinic(doctor.getClinicName()));
                        doctorAdapter.setSelectedDoctorId(doctor.getId());
                        break;
                    }
                }
                binding.etReason.setText(
                        getString(R.string.follow_up_reason, followUp.getReason()));
            }
        }

        // Check active appointment count & show warning / enforce max 3 bookings
        int activeCount = repo.getActiveAppointmentCountForCurrentPatient();
        if (activeCount >= MockDataRepository.MAX_ACTIVE_BOOKINGS_PER_PATIENT) {
            binding.layoutBookingWarning.setVisibility(View.VISIBLE);
            binding.tvBookingWarningTitle.setText("Maximum booking limit reached (3/3)");
            binding.tvBookingWarningBody.setText(
                    "You currently have 3 active appointments. Complete or cancel an existing booking before scheduling a new one.");
        } else if (activeCount > 0) {
            int remaining = MockDataRepository.MAX_ACTIVE_BOOKINGS_PER_PATIENT - activeCount;
            String apptWord = activeCount == 1 ? "appointment" : "appointments";
            binding.layoutBookingWarning.setVisibility(View.VISIBLE);
            binding.tvBookingWarningTitle.setText(
                    "You currently have " + activeCount + " active " + apptWord);
            binding.tvBookingWarningBody.setText(
                    "You can hold up to 3 active bookings at once (" + remaining + " remaining).");
        } else {
            binding.layoutBookingWarning.setVisibility(View.GONE);
        }

        setupTimeSlots(repo);
        updateSlotStyles();
        renderWizardStep();
    }

    private void renderWizardStep() {
        binding.step1Clinic.setVisibility(currentStep == 1 ? View.VISIBLE : View.GONE);
        binding.step2Doctor.setVisibility(currentStep == 2 ? View.VISIBLE : View.GONE);
        binding.step3Date.setVisibility(currentStep == 3 ? View.VISIBLE : View.GONE);
        binding.step4Time.setVisibility(currentStep == 4 ? View.VISIBLE : View.GONE);
        binding.step5Message.setVisibility(currentStep == 5 ? View.VISIBLE : View.GONE);
        binding.step6Review.setVisibility(currentStep == 6 ? View.VISIBLE : View.GONE);

        binding.progressWizard.setProgress(currentStep);
        binding.btnPrevStep.setVisibility(currentStep > 1 ? View.VISIBLE : View.GONE);

        String stepTitle;
        switch (currentStep) {
            case 1:
                stepTitle = "Step 1 of 6 · Choose a Clinic";
                binding.btnConfirm.setText("Next");
                break;
            case 2:
                stepTitle = "Step 2 of 6 · Choose a Doctor";
                if (selectedClinic != null) {
                    binding.tvSelectedClinicHeader.setText("Clinic: " + selectedClinic.getClinicName());
                }
                binding.btnConfirm.setText("Next");
                break;
            case 3:
                stepTitle = "Step 3 of 6 · Select a Date";
                binding.btnConfirm.setText("Next");
                break;
            case 4:
                stepTitle = "Step 4 of 6 · Select a Time";
                setupTimeSlots(MockDataRepository.getInstance());
                updateSlotStyles();
                binding.btnConfirm.setText("Next");
                break;
            case 5:
                stepTitle = "Step 5 of 6 · Add a Message";
                binding.btnConfirm.setText("Review");
                break;
            case 6:
            default:
                stepTitle = "Step 6 of 6 · Review & Book";
                populateReview();
                binding.btnConfirm.setText("Verify & Book");
                break;
        }
        binding.tvStepIndicator.setText(stepTitle);
    }

    private void populateReview() {
        if (selectedDoctor != null) {
            binding.tvReviewClinic.setText(
                    selectedDoctor.getClinicName() + " · " + selectedDoctor.getLocation());
            binding.tvReviewDoctor.setText(
                    selectedDoctor.getDoctorName()
                            + " · " + selectedDoctor.getSpecialty()
                            + "\nService Fee: PHP "
                            + String.format(Locale.US, "%.2f", selectedDoctor.getServiceFee()));
        }
        binding.tvReviewDateTime.setText(
                DateUtils.formatFullDate(selectedDateMillis) + " at " + selectedTime);
        String msg = binding.etReason.getText() == null
                ? "" : binding.etReason.getText().toString().trim();
        binding.tvReviewMessage.setText(msg.isEmpty() ? "General consultation" : msg);
    }

    private void handleWizardNext() {
        MockDataRepository repo = MockDataRepository.getInstance();
        if (repo.getActiveAppointmentCountForCurrentPatient()
                >= MockDataRepository.MAX_ACTIVE_BOOKINGS_PER_PATIENT) {
            Snackbar.make(binding.getRoot(),
                    "Maximum of 3 active appointments reached. Cancel or complete one first.",
                    Snackbar.LENGTH_LONG).show();
            return;
        }
        int activeDocId = selectedDoctor != null ? selectedDoctor.getId() : -1;
        switch (currentStep) {
            case 1:
                if (selectedClinic == null) {
                    Snackbar.make(binding.getRoot(), "Please choose a clinic to continue.", Snackbar.LENGTH_SHORT).show();
                    return;
                }
                currentStep = 2;
                renderWizardStep();
                break;
            case 2:
                if (selectedDoctor == null) {
                    Snackbar.make(binding.getRoot(), R.string.no_doctor_error, Snackbar.LENGTH_SHORT).show();
                    return;
                }
                if (repo.isDoctorCurrentlyBusy(selectedDoctor.getId())) {
                    Snackbar.make(binding.getRoot(),
                            selectedDoctor.getDoctorName() + " is currently in an appointment and cannot be selected.",
                            Snackbar.LENGTH_LONG).show();
                    return;
                }
                currentStep = 3;
                renderCalendar(repo);
                renderWizardStep();
                break;
            case 3:
                if (selectedDateMillis == -1L
                        || !repo.hasAnyAvailableSlotForBooking(selectedDateMillis, activeDocId, rescheduleAppointmentId)) {
                    binding.tvNoDateAvailable.setVisibility(View.VISIBLE);
                    return;
                }
                binding.tvNoDateAvailable.setVisibility(View.GONE);
                currentStep = 4;
                renderWizardStep();
                break;
            case 4:
                if (selectedTime == null || selectedTime.isEmpty()
                        || repo.isSlotUnavailableForBooking(selectedDateMillis, selectedTime, activeDocId, rescheduleAppointmentId)) {
                    binding.tvTimeError.setVisibility(View.VISIBLE);
                    return;
                }
                binding.tvTimeError.setVisibility(View.GONE);
                currentStep = 5;
                renderWizardStep();
                break;
            case 5:
                currentStep = 6;
                renderWizardStep();
                break;
            case 6:
                if (repo.isDoctorCurrentlyBusy(activeDocId)) {
                    Snackbar.make(binding.getRoot(),
                            "Selected doctor is currently in an appointment.",
                            Snackbar.LENGTH_LONG).show();
                    return;
                }
                if (repo.isSlotUnavailableForBooking(selectedDateMillis, selectedTime, activeDocId, rescheduleAppointmentId)) {
                    Snackbar.make(binding.getRoot(),
                            "That time slot was already booked. Please choose another time.",
                            Snackbar.LENGTH_LONG).show();
                    currentStep = 4;
                    renderWizardStep();
                    return;
                }
                launchBookingAuthActivity();
                break;
        }
    }

    private void launchBookingAuthActivity() {
        String doctorName = selectedDoctor != null ? selectedDoctor.getDoctorName() : "Doctor";
        String clinicInfo = selectedDoctor != null
                ? selectedDoctor.getClinicName() + " · PHP "
                        + String.format(Locale.US, "%.2f", selectedDoctor.getServiceFee())
                : "";
        String schedule = DateUtils.formatFullDate(selectedDateMillis) + " at " + selectedTime;
        Intent intent = BookingAuthActivity.createIntent(this, doctorName, clinicInfo, schedule);
        bookingAuthLauncher.launch(intent);
    }

    private void finalizeNewBooking() {
        String reason = binding.etReason.getText() == null
                ? "" : binding.etReason.getText().toString().trim();
        if (reason.isEmpty()) {
            reason = getString(R.string.follow_up_label);
        }

        MockDataRepository repo = MockDataRepository.getInstance();
        Appointment created = repo.createAppointment(
                selectedDoctor, selectedDateMillis, selectedTime, reason);
        if (followUpId != -1) {
            repo.markFollowUpBooked(followUpId);
        }
        NotificationHelper.notifyBookingConfirmed(this, created);
        NotificationHelper.notifyClinicNewBooking(this, created);
        ReminderScheduler.scheduleForAppointment(this, created, repo.getCurrentPatient());

        String body = getString(
                R.string.booking_success_body,
                created.getDoctor().getDoctorName(),
                created.getDoctor().getClinicName(),
                created.getFormattedFullDate(),
                created.getTime()
        );
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.booking_success_title)
                .setMessage(body)
                .setCancelable(false)
                .setPositiveButton(R.string.action_done, (d, w) -> finish())
                .show();
    }

    private void confirmReschedule() {
        MockDataRepository repo = MockDataRepository.getInstance();
        int activeDocId = selectedDoctor != null ? selectedDoctor.getId() : -1;
        if (selectedDateMillis == -1L
                || !repo.hasAnyAvailableSlotForBooking(selectedDateMillis, activeDocId, rescheduleAppointmentId)) {
            binding.tvNoDateAvailable.setVisibility(View.VISIBLE);
            return;
        }
        if (selectedTime == null || selectedTime.isEmpty()
                || repo.isSlotUnavailableForBooking(selectedDateMillis, selectedTime, activeDocId, rescheduleAppointmentId)) {
            binding.tvTimeError.setVisibility(View.VISIBLE);
            return;
        }

        Appointment requested = repo.requestReschedule(
                rescheduleAppointmentId, selectedDateMillis, selectedTime);
        if (requested != null) {
            String body = getString(
                    R.string.reschedule_request_body,
                    requested.getDoctor().getDoctorName(),
                    DateUtils.formatFullDate(selectedDateMillis),
                    selectedTime
            );
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.reschedule_request_title)
                    .setMessage(body)
                    .setCancelable(false)
                    .setPositiveButton(R.string.action_done, (d, w) -> finish())
                    .show();
        }
    }
}
