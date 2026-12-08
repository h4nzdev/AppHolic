package com.appholic.app.ui.clinic;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityPatientDocumentsBinding;
import com.appholic.app.databinding.ItemPatientDocumentBinding;
import com.appholic.app.model.PatientDocument;

import java.util.List;

public class PatientDocumentsActivity extends AppCompatActivity {

    public static final String EXTRA_PATIENT_ID = "extra_patient_id";
    public static final String EXTRA_PATIENT_NAME = "extra_patient_name";
    public static final String EXTRA_READ_ONLY = "extra_read_only";

    private ActivityPatientDocumentsBinding binding;
    private String patientId;
    private String patientName;
    private boolean readOnly;

    public static void start(Context context, String patientId, String patientName, boolean readOnly) {
        Intent intent = new Intent(context, PatientDocumentsActivity.class);
        intent.putExtra(EXTRA_PATIENT_ID, patientId);
        intent.putExtra(EXTRA_PATIENT_NAME, patientName);
        intent.putExtra(EXTRA_READ_ONLY, readOnly);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPatientDocumentsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        patientId = getIntent().getStringExtra(EXTRA_PATIENT_ID);
        patientName = getIntent().getStringExtra(EXTRA_PATIENT_NAME);
        readOnly = getIntent().getBooleanExtra(EXTRA_READ_ONLY, false);
        if (patientId == null) {
            finish();
            return;
        }
        binding.tvDocumentsSubtitle.setText(
                (patientName == null ? "Patient" : patientName) + " (" + patientId + ")");

        if (readOnly) {
            binding.fabAddDocument.setVisibility(View.GONE);
        } else {
            binding.fabAddDocument.setVisibility(View.VISIBLE);
            binding.fabAddDocument.setOnClickListener(v ->
                    AddDocumentActivity.start(this, patientId, patientName));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderDocuments();
    }

    private void renderDocuments() {
        List<PatientDocument> docs = MockDataRepository.getInstance().getDocumentsForPatient(patientId);
        binding.documentsContainer.removeAllViews();

        if (docs.isEmpty()) {
            binding.emptyDocumentsState.setVisibility(View.VISIBLE);
            binding.documentsContainer.setVisibility(View.GONE);
            return;
        }

        binding.emptyDocumentsState.setVisibility(View.GONE);
        binding.documentsContainer.setVisibility(View.VISIBLE);

        LayoutInflater inflater = LayoutInflater.from(this);
        for (PatientDocument doc : docs) {
            ItemPatientDocumentBinding row = ItemPatientDocumentBinding.inflate(
                    inflater, binding.documentsContainer, false);
            row.tvDocTitle.setText(doc.getTitle());
            row.tvDocCategory.setText(doc.getCategory());
            row.tvDocDate.setText("Added " + doc.getFormattedDate());

            if (!doc.getFileName().isEmpty()) {
                row.tvDocFile.setText("File: " + doc.getFileName());
                row.tvDocFile.setVisibility(View.VISIBLE);
            } else {
                row.tvDocFile.setVisibility(View.GONE);
            }

            if (!doc.getNotes().isEmpty()) {
                row.tvDocNotes.setText(doc.getNotes());
                row.tvDocNotes.setVisibility(View.VISIBLE);
            } else {
                row.tvDocNotes.setVisibility(View.GONE);
            }
            binding.documentsContainer.addView(row.getRoot());
        }
    }
}
