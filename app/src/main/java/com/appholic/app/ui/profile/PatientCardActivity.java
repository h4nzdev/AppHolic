package com.appholic.app.ui.profile;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.appholic.app.R;
import com.appholic.app.data.MockDataRepository;
import com.appholic.app.databinding.ActivityPatientCardBinding;
import com.appholic.app.model.Patient;
import com.appholic.app.util.QrCodeHelper;
import com.google.android.material.snackbar.Snackbar;

public class PatientCardActivity extends AppCompatActivity {

    private ActivityPatientCardBinding binding;
    private boolean showingBack = false;
    private boolean animating = false;
    private boolean inFullScreen = false;
    private float originalBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
    private Patient patient;
    private Bitmap qrBitmap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPatientCardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        patient = MockDataRepository.getInstance().getCurrentPatient();
        renderCard();

        float scale = getResources().getDisplayMetrics().density;
        binding.cardFront.setCameraDistance(8000 * scale);
        binding.cardBack.setCameraDistance(8000 * scale);

        View.OnClickListener flipListener = v -> flipCard();
        binding.cardFlipContainer.setOnClickListener(flipListener);
        binding.btnFlipCard.setOnClickListener(flipListener);

        binding.btnFullScreen.setOnClickListener(v -> enterFullScreen());
        binding.btnExitFullscreen.setOnClickListener(v -> exitFullScreen());
        binding.btnFsFlip.setOnClickListener(v -> toggleFullScreenSide());
        binding.fsCardFront.setOnClickListener(v -> toggleFullScreenSide());
        binding.fsCardBack.setOnClickListener(v -> toggleFullScreenSide());

        binding.btnDownloadCardPdf.setOnClickListener(v -> {
            String fileName = QrCodeHelper.savePrintableCardPdf(this, patient, qrBitmap);
            if (fileName != null) {
                Snackbar.make(binding.getRoot(),
                        getString(R.string.card_downloaded_msg, fileName),
                        Snackbar.LENGTH_LONG).show();
            } else {
                Snackbar.make(binding.getRoot(),
                        R.string.card_download_failed,
                        Snackbar.LENGTH_SHORT).show();
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (inFullScreen) {
                    exitFullScreen();
                } else {
                    finish();
                }
            }
        });
    }

    private void renderCard() {
        String initials = patient.getInitials();
        String idLabel = "Patient · " + patient.getId();

        // Normal card
        binding.tvCardAvatar.setText(initials);
        binding.tvCardName.setText(patient.getFullName());
        binding.tvCardPatientId.setText(idLabel);
        binding.tvBackIdMini.setText("APPHOLIC · " + patient.getId());

        // Full-screen card
        binding.tvFsAvatar.setText(initials);
        binding.tvFsName.setText(patient.getFullName());
        binding.tvFsPatientId.setText(idLabel);
        binding.tvFsBackInfo.setText("APPHOLIC · " + patient.getId());

        // Summary below card
        binding.tvSummaryPatientId.setText(getString(R.string.patient_id, patient.getId()));
        binding.tvSummaryPhone.setText("Phone: " + patient.getPhone());
        binding.tvSummaryEmail.setText(patient.getEmail());

        String payload = QrCodeHelper.buildPatientPayload(patient);
        qrBitmap = QrCodeHelper.generateCardQrBitmap(payload, 600);
        if (qrBitmap != null) {
            binding.ivQrCode.setImageBitmap(qrBitmap);
            binding.ivFsQrCode.setImageBitmap(qrBitmap);
        }
    }

    private void enterFullScreen() {
        inFullScreen = true;
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        originalBrightness = lp.screenBrightness;
        lp.screenBrightness = 1.0f;
        getWindow().setAttributes(lp);

        syncFullScreenViews();
        binding.fullscreenOverlay.setVisibility(View.VISIBLE);
    }

    private void exitFullScreen() {
        inFullScreen = false;
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = originalBrightness;
        getWindow().setAttributes(lp);

        binding.fullscreenOverlay.setVisibility(View.GONE);
        // Sync normal card side with full-screen state
        binding.cardFront.setVisibility(showingBack ? View.GONE : View.VISIBLE);
        binding.cardBack.setVisibility(showingBack ? View.VISIBLE : View.GONE);
        binding.btnFlipCard.setText(showingBack
                ? R.string.action_flip_to_front
                : R.string.action_flip_to_back);
    }

    private void toggleFullScreenSide() {
        showingBack = !showingBack;
        syncFullScreenViews();
    }

    private void syncFullScreenViews() {
        binding.fsCardFront.setVisibility(showingBack ? View.GONE : View.VISIBLE);
        binding.fsCardBack.setVisibility(showingBack ? View.VISIBLE : View.GONE);
        binding.btnFsFlip.setText(showingBack
                ? R.string.action_flip_to_front
                : R.string.action_flip_to_back);
    }

    private void flipCard() {
        if (animating) {
            return;
        }
        animating = true;
        View outgoing = showingBack ? binding.cardBack : binding.cardFront;
        View incoming = showingBack ? binding.cardFront : binding.cardBack;

        outgoing.animate()
                .rotationY(90f)
                .setDuration(180)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        outgoing.setVisibility(View.GONE);
                        outgoing.setRotationY(0f);

                        incoming.setRotationY(-90f);
                        incoming.setVisibility(View.VISIBLE);
                        incoming.animate()
                                .rotationY(0f)
                                .setDuration(180)
                                .setListener(new AnimatorListenerAdapter() {
                                    @Override
                                    public void onAnimationEnd(Animator anim) {
                                        showingBack = !showingBack;
                                        binding.btnFlipCard.setText(showingBack
                                                ? R.string.action_flip_to_front
                                                : R.string.action_flip_to_back);
                                        animating = false;
                                    }
                                })
                                .start();
                    }
                })
                .start();
    }
}
