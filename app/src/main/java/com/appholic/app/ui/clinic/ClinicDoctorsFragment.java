package com.appholic.app.ui.clinic;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.FragmentClinicDoctorsBinding;
import com.appholic.app.databinding.ItemDoctorGridBinding;
import com.appholic.app.model.ClinicStaff;
import com.appholic.app.model.DoctorClinic;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ClinicDoctorsFragment extends Fragment {

    private static final String FILTER_ALL = "All";

    private FragmentClinicDoctorsBinding binding;
    private String selectedSpecialty = FILTER_ALL;
    private int highlightedDoctorId = -1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentClinicDoctorsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.btnTopAddDoctor.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddDoctorActivity.class)));

        binding.btnToggleFilters.setOnClickListener(v -> {
            boolean showing = binding.scrollSpecialtyFilters.getVisibility() == View.VISIBLE;
            binding.scrollSpecialtyFilters.setVisibility(showing ? View.GONE : View.VISIBLE);
        });

        binding.etSearchDoctors.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderDoctorsGrid(s == null ? "" : s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshAll();
    }

    private void refreshAll() {
        if (binding == null) {
            return;
        }
        MockDataRepository repo = MockDataRepository.getInstance();
        ClinicStaff staff = repo.getCurrentClinicStaff();
        List<DoctorClinic> allDoctors = repo.getDoctorsByClinic(staff.getClinicName());

        Set<String> specialties = new LinkedHashSet<>();
        specialties.add(FILTER_ALL);
        for (DoctorClinic d : allDoctors) {
            if (d.getSpecialty() != null && !d.getSpecialty().trim().isEmpty()) {
                specialties.add(d.getSpecialty().trim());
            }
        }
        if (!specialties.contains(selectedSpecialty)) {
            selectedSpecialty = FILTER_ALL;
        }
        renderSpecialtyChips(specialties);

        String query = binding.etSearchDoctors.getText() == null
                ? "" : binding.etSearchDoctors.getText().toString();
        renderDoctorsGrid(query);
    }

    private void renderSpecialtyChips(Set<String> specialties) {
        binding.chipGroupSpecialties.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (String spec : specialties) {
            Chip chip = (Chip) inflater.inflate(
                    R.layout.item_clinic_slot_chip, binding.chipGroupSpecialties, false);
            chip.setId(View.generateViewId());
            chip.setText(spec);
            chip.setCheckable(true);
            chip.setChecked(spec.equals(selectedSpecialty));
            chip.setOnClickListener(v -> {
                selectedSpecialty = spec;
                String query = binding.etSearchDoctors.getText() == null
                        ? "" : binding.etSearchDoctors.getText().toString();
                renderDoctorsGrid(query);
            });
            binding.chipGroupSpecialties.addView(chip);
        }
    }

    private void renderDoctorsGrid(String query) {
        if (binding == null) {
            return;
        }
        MockDataRepository repo = MockDataRepository.getInstance();
        ClinicStaff staff = repo.getCurrentClinicStaff();
        List<DoctorClinic> allDoctors = repo.getDoctorsByClinic(staff.getClinicName());

        String needle = query == null ? "" : query.trim().toLowerCase(Locale.getDefault());
        List<DoctorClinic> filtered = new ArrayList<>();
        for (DoctorClinic d : allDoctors) {
            boolean matchesSpec = FILTER_ALL.equals(selectedSpecialty)
                    || d.getSpecialty().trim().equalsIgnoreCase(selectedSpecialty);
            boolean matchesQuery = needle.isEmpty()
                    || d.getDoctorName().toLowerCase(Locale.getDefault()).contains(needle)
                    || d.getSpecialty().toLowerCase(Locale.getDefault()).contains(needle);
            if (matchesSpec && matchesQuery) {
                filtered.add(d);
            }
        }

        binding.doctorsGrid.removeAllViews();
        boolean isEmpty = filtered.isEmpty();
        binding.emptyDoctorsState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        binding.doctorsGrid.setVisibility(isEmpty ? View.GONE : View.VISIBLE);

        if (isEmpty) {
            return;
        }

        // Default highlight on the first doctor if none selected yet (gives instant visual anchor like reference)
        boolean highlightedStillPresent = false;
        for (DoctorClinic d : filtered) {
            if (d.getId() == highlightedDoctorId) {
                highlightedStillPresent = true;
                break;
            }
        }
        if (!highlightedStillPresent) {
            highlightedDoctorId = filtered.get(0).getId();
        }

        float density = getResources().getDisplayMetrics().density;
        int halfGap = (int) (6 * density);
        int bottomGap = (int) (12 * density);

        int tealBg = ContextCompat.getColor(requireContext(), R.color.brand_teal);
        int white = ContextCompat.getColor(requireContext(), R.color.white);
        int white80 = ContextCompat.getColor(requireContext(), R.color.white_80);
        int textPrimary = ContextCompat.getColor(requireContext(), R.color.text_primary);
        int textSecondary = ContextCompat.getColor(requireContext(), R.color.text_secondary);
        int tealDark = ContextCompat.getColor(requireContext(), R.color.brand_teal_dark);
        int borderSlate = ContextCompat.getColor(requireContext(), R.color.border_slate);

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i < filtered.size(); i++) {
            DoctorClinic doctor = filtered.get(i);
            boolean isHighlighted = doctor.getId() == highlightedDoctorId;

            ItemDoctorGridBinding item = ItemDoctorGridBinding.inflate(
                    inflater, binding.doctorsGrid, false);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.columnSpec = GridLayout.spec(i % 2, 1f);
            params.rowSpec = GridLayout.spec(i / 2);
            params.setMargins(
                    (i % 2 == 0) ? 0 : halfGap,
                    0,
                    (i % 2 == 0) ? halfGap : 0,
                    bottomGap);
            item.getRoot().setLayoutParams(params);

            item.tvGridAvatar.setText(doctor.getInitials());
            item.tvGridDoctorName.setText(doctor.getDoctorName());
            item.tvGridSpecialty.setText(doctor.getSpecialty());
            item.tvGridFee.setText(String.format(Locale.US, "PHP %,.0f", doctor.getServiceFee()));

            if (isHighlighted) {
                item.cardDoctorGrid.setCardBackgroundColor(tealBg);
                item.cardDoctorGrid.setStrokeWidth(0);
                item.tvGridAvatar.setBackgroundTintList(ColorStateList.valueOf(white));
                item.tvGridAvatar.setTextColor(tealDark);
                item.tvGridDoctorName.setTextColor(white);
                item.tvGridSpecialty.setTextColor(white80);
                item.tvGridFee.setTextColor(white);
                item.tvGridSub.setTextColor(white80);
                item.btnGridOpen.setBackgroundResource(R.drawable.bg_circle_white);
                item.ivGridArrow.setImageTintList(ColorStateList.valueOf(tealDark));
            } else {
                item.cardDoctorGrid.setCardBackgroundColor(white);
                item.cardDoctorGrid.setStrokeColor(borderSlate);
                item.cardDoctorGrid.setStrokeWidth((int) density);
                item.tvGridAvatar.setBackgroundTintList(ColorStateList.valueOf(doctor.getAvatarColor()));
                item.tvGridAvatar.setTextColor(tealDark);
                item.tvGridDoctorName.setTextColor(textPrimary);
                item.tvGridSpecialty.setTextColor(textSecondary);
                item.tvGridFee.setTextColor(textPrimary);
                item.tvGridSub.setTextColor(textSecondary);
                item.btnGridOpen.setBackgroundResource(R.drawable.bg_circle_teal_light);
                item.ivGridArrow.setImageTintList(ColorStateList.valueOf(tealDark));
            }

            View.OnClickListener openEdit = v -> {
                Intent intent = new Intent(requireContext(), AddDoctorActivity.class);
                intent.putExtra(AddDoctorActivity.EXTRA_DOCTOR_ID, doctor.getId());
                startActivity(intent);
            };

            item.btnGridOpen.setOnClickListener(openEdit);
            item.cardDoctorGrid.setOnClickListener(v -> {
                if (highlightedDoctorId == doctor.getId()) {
                    openEdit.onClick(v);
                } else {
                    highlightedDoctorId = doctor.getId();
                    String q = binding.etSearchDoctors.getText() == null
                            ? "" : binding.etSearchDoctors.getText().toString();
                    renderDoctorsGrid(q);
                }
            });

            binding.doctorsGrid.addView(item.getRoot());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
