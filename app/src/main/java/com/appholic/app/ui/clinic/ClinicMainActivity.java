package com.appholic.app.ui.clinic;

import android.Manifest;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.IdRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.appholic.app.R;
import com.appholic.app.databinding.ActivityClinicMainBinding;
import com.appholic.app.util.NotificationHelper;

public class ClinicMainActivity extends AppCompatActivity {

    private ActivityClinicMainBinding binding;
    private int currentTabId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityClinicMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        NotificationHelper.ensureChannel(this);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                    this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1002);
        }

        binding.tabClinicQueue.setOnClickListener(v -> selectTab(R.id.clinic_nav_queue));
        binding.tabClinicSchedule.setOnClickListener(v -> selectTab(R.id.clinic_nav_schedule));
        binding.tabClinicDoctors.setOnClickListener(v -> selectTab(R.id.clinic_nav_doctors));
        binding.tabClinicPatients.setOnClickListener(v -> selectTab(R.id.clinic_nav_patients));
        binding.tabClinicSettings.setOnClickListener(v -> selectTab(R.id.clinic_nav_settings));

        if (savedInstanceState == null) {
            selectTab(R.id.clinic_nav_queue);
        }
    }

    public void selectTab(@IdRes int itemId) {
        if (binding == null || itemId == currentTabId) {
            return;
        }
        Fragment fragment = fragmentFor(itemId);
        if (fragment == null) {
            return;
        }
        currentTabId = itemId;
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.clinicFragmentContainer, fragment)
                .commit();
        updateDockSelection(itemId);
    }

    private void updateDockSelection(@IdRes int selectedId) {
        styleTab(binding.bgClinicQueue, binding.ivClinicQueue, selectedId == R.id.clinic_nav_queue);
        styleTab(binding.bgClinicSchedule, binding.ivClinicSchedule, selectedId == R.id.clinic_nav_schedule);
        styleTab(binding.bgClinicDoctors, binding.ivClinicDoctors, selectedId == R.id.clinic_nav_doctors);
        styleTab(binding.bgClinicPatients, binding.ivClinicPatients, selectedId == R.id.clinic_nav_patients);
        styleTab(binding.bgClinicSettings, binding.ivClinicSettings, selectedId == R.id.clinic_nav_settings);
    }

    private void styleTab(View circleBg, ImageView icon, boolean active) {
        int activeTint = ContextCompat.getColor(this, R.color.white);
        int inactiveTint = ContextCompat.getColor(this, R.color.text_secondary);
        if (active) {
            circleBg.setVisibility(View.VISIBLE);
            circleBg.setScaleX(0.85f);
            circleBg.setScaleY(0.85f);
            circleBg.animate().scaleX(1f).scaleY(1f).setDuration(160).start();
            icon.setImageTintList(ColorStateList.valueOf(activeTint));
        } else {
            circleBg.setVisibility(View.INVISIBLE);
            icon.setImageTintList(ColorStateList.valueOf(inactiveTint));
        }
    }

    private Fragment fragmentFor(@IdRes int itemId) {
        if (itemId == R.id.clinic_nav_queue) {
            return new ClinicDashboardFragment();
        } else if (itemId == R.id.clinic_nav_schedule) {
            return new ClinicScheduleFragment();
        } else if (itemId == R.id.clinic_nav_doctors) {
            return new ClinicDoctorsFragment();
        } else if (itemId == R.id.clinic_nav_patients) {
            return new ClinicPatientsFragment();
        } else if (itemId == R.id.clinic_nav_settings) {
            return new ClinicProfileFragment();
        }
        return null;
    }
}
