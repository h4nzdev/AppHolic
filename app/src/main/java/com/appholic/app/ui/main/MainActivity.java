package com.appholic.app.ui.main;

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
import com.appholic.app.databinding.ActivityMainBinding;
import com.appholic.app.ui.appointments.AppointmentsFragment;
import com.appholic.app.ui.dashboard.DashboardFragment;
import com.appholic.app.ui.journey.JourneyFragment;
import com.appholic.app.ui.profile.ProfileFragment;
import com.appholic.app.util.NotificationHelper;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private int currentTabId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        NotificationHelper.ensureChannel(this);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                    this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1001);
        }

        binding.tabHome.setOnClickListener(v -> selectTab(R.id.nav_home));
        binding.tabAppointments.setOnClickListener(v -> selectTab(R.id.nav_appointments));
        binding.tabJourney.setOnClickListener(v -> selectTab(R.id.nav_journey));
        binding.tabProfile.setOnClickListener(v -> selectTab(R.id.nav_profile));

        if (savedInstanceState == null) {
            selectTab(R.id.nav_home);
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
                .replace(R.id.fragmentContainer, fragment)
                .commit();
        updateDockSelection(itemId);
    }

    private void updateDockSelection(@IdRes int selectedId) {
        styleTab(binding.bgHome, binding.ivHome, selectedId == R.id.nav_home);
        styleTab(binding.bgAppointments, binding.ivAppointments, selectedId == R.id.nav_appointments);
        styleTab(binding.bgJourney, binding.ivJourney, selectedId == R.id.nav_journey);
        styleTab(binding.bgProfile, binding.ivProfile, selectedId == R.id.nav_profile);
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
        if (itemId == R.id.nav_home) {
            return new DashboardFragment();
        } else if (itemId == R.id.nav_appointments) {
            return new AppointmentsFragment();
        } else if (itemId == R.id.nav_journey) {
            return new JourneyFragment();
        } else if (itemId == R.id.nav_profile) {
            return new ProfileFragment();
        }
        return null;
    }
}
