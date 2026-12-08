package com.appholic.app.ui.clinic;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.GridLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityManageDoctorsBinding;
import com.appholic.app.databinding.ItemDoctorGridBinding;
import com.appholic.app.model.ClinicStaff;
import com.appholic.app.model.DoctorClinic;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ManageDoctorsActivity extends AppCompatActivity {

    private ActivityManageDoctorsBinding binding;
    private int highlightedDoctorId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityManageDoctorsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnTopAddDoctor.setOnClickListener(v ->
                startActivity(new Intent(this, AddDoctorActivity.class)));

        binding.etSearchDoctors.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderDoctors(s == null ? "" : s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        String query = binding.etSearchDoctors.getText() == null
                ? "" : binding.etSearchDoctors.getText().toString();
        renderDoctors(query);
    }

    private void renderDoctors(String query) {
        MockDataRepository repo = MockDataRepository.getInstance();
        ClinicStaff staff = repo.getCurrentClinicStaff();
        List<DoctorClinic> all = repo.getDoctorsByClinic(staff.getClinicName());

        String needle = query == null ? "" : query.trim().toLowerCase(Locale.getDefault());
        List<DoctorClinic> filtered = new ArrayList<>();
        for (DoctorClinic d : all) {
            if (needle.isEmpty()
                    || d.getDoctorName().toLowerCase(Locale.getDefault()).contains(needle)
                    || d.getSpecialty().toLowerCase(Locale.getDefault()).contains(needle)) {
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

        boolean found = false;
        for (DoctorClinic d : filtered) {
            if (d.getId() == highlightedDoctorId) {
                found = true;
                break;
            }
        }
        if (!found) {
            highlightedDoctorId = filtered.get(0).getId();
        }

        float density = getResources().getDisplayMetrics().density;
        int halfGap = (int) (6 * density);
        int bottomGap = (int) (12 * density);

        int tealBg = ContextCompat.getColor(this, R.color.brand_teal);
        int white = ContextCompat.getColor(this, R.color.white);
        int white80 = ContextCompat.getColor(this, R.color.white_80);
        int textPrimary = ContextCompat.getColor(this, R.color.text_primary);
        int textSecondary = ContextCompat.getColor(this, R.color.text_secondary);
        int tealDark = ContextCompat.getColor(this, R.color.brand_teal_dark);
        int borderSlate = ContextCompat.getColor(this, R.color.border_slate);

        LayoutInflater inflater = LayoutInflater.from(this);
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
                Intent intent = new Intent(this, AddDoctorActivity.class);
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
                    renderDoctors(q);
                }
            });

            binding.doctorsGrid.addView(item.getRoot());
        }
    }
}
