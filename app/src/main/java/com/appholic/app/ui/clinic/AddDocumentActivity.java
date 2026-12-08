package com.appholic.app.ui.clinic;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityAddDocumentBinding;

public class AddDocumentActivity extends AppCompatActivity {

    public static final String EXTRA_PATIENT_ID = "extra_patient_id";
    public static final String EXTRA_PATIENT_NAME = "extra_patient_name";

    private ActivityAddDocumentBinding binding;
    private String patientId;
    private String pickedFileName = "";

    private final ActivityResultLauncher<String[]> filePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    pickedFileName = resolveFileName(uri);
                    binding.tvPickedFileName.setText("Attached: " + pickedFileName);
                    binding.tvPickedFileName.setVisibility(View.VISIBLE);
                }
            });

    public static void start(Context context, String patientId, String patientName) {
        Intent intent = new Intent(context, AddDocumentActivity.class);
        intent.putExtra(EXTRA_PATIENT_ID, patientId);
        intent.putExtra(EXTRA_PATIENT_NAME, patientName);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddDocumentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        patientId = getIntent().getStringExtra(EXTRA_PATIENT_ID);
        String patientName = getIntent().getStringExtra(EXTRA_PATIENT_NAME);
        if (patientId == null) {
            finish();
            return;
        }
        binding.tvTargetPatient.setText(
                (patientName == null ? "Patient" : patientName) + " (" + patientId + ")");

        binding.etDocTitle.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.tilDocTitle.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.btnPickFile.setOnClickListener(v ->
                filePickerLauncher.launch(new String[]{"application/pdf", "image/*", "*/*"}));

        binding.btnSaveDocument.setOnClickListener(v -> saveDocument());
    }

    private void saveDocument() {
        String title = binding.etDocTitle.getText() == null
                ? "" : binding.etDocTitle.getText().toString().trim();
        if (title.isEmpty()) {
            binding.tilDocTitle.setError("Enter a document title");
            return;
        }
        String notes = binding.etDocNotes.getText() == null
                ? "" : binding.etDocNotes.getText().toString().trim();
        String category = selectedCategory();

        MockDataRepository.getInstance().addPatientDocument(
                patientId, title, category, notes, pickedFileName);
        Toast.makeText(this, "Document saved to patient record.", Toast.LENGTH_SHORT).show();
        finish();
    }

    private String selectedCategory() {
        int id = binding.chipGroupCategory.getCheckedChipId();
        if (id == R.id.chipRx) {
            return "Prescription";
        } else if (id == R.id.chipCert) {
            return "Med Cert";
        } else if (id == R.id.chipScan) {
            return "Scan / X-Ray";
        }
        return "Lab Result";
    }

    private String resolveFileName(Uri uri) {
        String name = uri.getLastPathSegment();
        try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    name = cursor.getString(idx);
                }
            }
        } catch (Exception ignored) {
        }
        return name == null ? "document" : name;
    }
}
