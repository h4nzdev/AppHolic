package com.appholic.app.ui.clinic;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.FragmentClinicPatientsBinding;
import com.appholic.app.model.Appointment;
import com.appholic.app.model.ClinicStaff;
import com.appholic.app.model.Patient;
import com.appholic.app.util.DateUtils;
import com.appholic.app.util.QrCodeHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.zxing.client.android.Intents;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.util.List;

public class ClinicPatientsFragment extends Fragment
        implements ClinicPatientAdapter.OnPatientClickListener {

    private FragmentClinicPatientsBinding binding;
    private ClinicPatientAdapter adapter;

    private final ActivityResultLauncher<ScanOptions> qrScanLauncher =
            registerForActivityResult(new ScanContract(), result -> {
                if (result == null || result.getContents() == null) {
                    return;
                }
                handleScannedQr(result.getContents());
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentClinicPatientsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adapter = new ClinicPatientAdapter(this);
        binding.rvPatients.setAdapter(adapter);

        binding.fabScanPatientQr.setOnClickListener(v -> launchQrScanner());

        binding.etSearchPatients.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadPatients(s == null ? "" : s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        String query = binding.etSearchPatients.getText() == null
                ? "" : binding.etSearchPatients.getText().toString();
        loadPatients(query);
    }

    private void loadPatients(String query) {
        if (binding == null) {
            return;
        }
        List<Patient> results = MockDataRepository.getInstance().searchClinicPatients(query);
        adapter.submitList(results);
        String word = results.size() == 1 ? "Patient" : "Patients";
        binding.tvPatientsCountLabel.setText(results.size() + " " + word + " found in");
        boolean isEmpty = results.isEmpty();
        binding.emptyPatientsState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        binding.rvPatients.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onPatientClick(Patient patient) {
        PatientDetailActivity.start(requireContext(), patient.getId());
    }

    private void launchQrScanner() {
        ScanOptions options = new ScanOptions();
        options.setDesiredBarcodeFormats(ScanOptions.QR_CODE);
        options.setPrompt(getString(R.string.qr_scan_prompt));
        options.setBeepEnabled(true);
        options.setOrientationLocked(false);
        options.addExtra(Intents.Scan.SCAN_TYPE, Intents.Scan.MIXED_SCAN);
        qrScanLauncher.launch(options);
    }

    private void handleScannedQr(String rawContent) {
        if (binding == null) {
            return;
        }
        Patient scanned = QrCodeHelper.parsePatientPayload(rawContent);
        if (scanned == null) {
            Snackbar.make(binding.getRoot(), R.string.qr_invalid_code, Snackbar.LENGTH_LONG).show();
            return;
        }

        boolean added = MockDataRepository.getInstance().importPatientFromQr(scanned);
        String query = binding.etSearchPatients.getText() == null
                ? "" : binding.etSearchPatients.getText().toString();
        loadPatients(query);

        String message = added
                ? getString(R.string.qr_patient_added, scanned.getFullName(), scanned.getId())
                : getString(R.string.qr_patient_exists, scanned.getFullName(), scanned.getId());
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG)
                .setAction("View", v -> PatientDetailActivity.start(requireContext(), scanned.getId()))
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
