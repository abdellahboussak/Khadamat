/*
 * Projet : KHADAMAT
 * Fichier : VerificationActivity.java
 * Description : Demande de verification du professionnel : CIN, nom de la carte, photo de la carte et selfie
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat;

import android.content.ActivityNotFoundException;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.core.ImageUtil;
import com.example.khadamat.viewmodel.ProviderViewModel;

import java.io.File;
import java.io.IOException;

public class VerificationActivity extends BaseActivity {

    private ProviderViewModel viewModel;
    private EditText etCin, etCardName;
    private ImageView ivCard, ivSelfie;
    private ProgressBar progress;
    private Button btnSend;
    private Uri cardUri, selfieUri;
    private boolean busy = false;

    private ActivityResultLauncher<String> pickCard, pickSelfie;
    private ActivityResultLauncher<Uri> takeCard, takeSelfie;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AppContainer.get().session.isLoggedIn()) {
            goToLogin();
            return;
        }
        setContentView(R.layout.activity_verification);
        setTitle(R.string.title_verification);

        etCin = findViewById(R.id.etCin);
        etCardName = findViewById(R.id.etCardName);
        ivCard = findViewById(R.id.ivCard);
        ivSelfie = findViewById(R.id.ivSelfie);
        progress = findViewById(R.id.progress);
        btnSend = findViewById(R.id.btnSend);
        viewModel = new ViewModelProvider(this).get(ProviderViewModel.class);

        pickCard = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> setCard(uri));
        pickSelfie = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> setSelfie(uri));
        takeCard = registerForActivityResult(new ActivityResultContracts.TakePicture(),
                ok -> setCard(Boolean.TRUE.equals(ok) ? cardUri : null));
        takeSelfie = registerForActivityResult(new ActivityResultContracts.TakePicture(),
                ok -> setSelfie(Boolean.TRUE.equals(ok) ? selfieUri : null));

        findViewById(R.id.btnCardGallery).setOnClickListener(v -> pickCard.launch("image/*"));
        findViewById(R.id.btnSelfieGallery).setOnClickListener(v -> pickSelfie.launch("image/*"));
        findViewById(R.id.btnCardCamera).setOnClickListener(v -> {
            cardUri = cacheUri("card.jpg");
            launchCamera(takeCard, cardUri);
        });
        findViewById(R.id.btnSelfieCamera).setOnClickListener(v -> {
            selfieUri = cacheUri("selfie.jpg");
            launchCamera(takeSelfie, selfieUri);
        });
        btnSend.setOnClickListener(v -> send());

        viewModel.loading.observe(this, loading -> {
            busy = Boolean.TRUE.equals(loading);
            progress.setVisibility(busy ? View.VISIBLE : View.GONE);
            btnSend.setEnabled(!busy);
        });
        viewModel.verificationSent.observe(this, sent -> {
            if (Boolean.TRUE.equals(sent)) {
                viewModel.clearVerificationSent();
                Toast.makeText(this, R.string.msg_verification_sent, Toast.LENGTH_LONG).show();
                finish();
            }
        });
        viewModel.error.observe(this, code -> {
            if (code != null) {
                viewModel.clearError();
                showError(code);
            }
        });
    }

    /** Fichier temporaire (dossier cache/images) dans lequel l'appareil photo ecrit la photo. */
    private Uri cacheUri(String name) {
        File dir = new File(getCacheDir(), "images");
        if (!dir.exists() && !dir.mkdirs()) {
            Toast.makeText(this, R.string.msg_image_unreadable, Toast.LENGTH_SHORT).show();
        }
        return FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", new File(dir, name));
    }

    private void launchCamera(ActivityResultLauncher<Uri> launcher, Uri target) {
        try {
            launcher.launch(target);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.msg_no_camera, Toast.LENGTH_LONG).show();
        }
    }

    private void setCard(Uri uri) {
        if (uri != null && showPreview(ivCard, uri)) {
            cardUri = uri;
        }
    }

    private void setSelfie(Uri uri) {
        if (uri != null && showPreview(ivSelfie, uri)) {
            selfieUri = uri;
        }
    }

    private boolean showPreview(ImageView target, Uri uri) {
        try {
            Bitmap preview = ImageUtil.preview(getContentResolver(), uri);
            target.setImageBitmap(preview);
            return true;
        } catch (IOException | RuntimeException e) {
            Toast.makeText(this, R.string.msg_image_unreadable, Toast.LENGTH_LONG).show();
            return false;
        }
    }

    private void send() {
        if (busy) {
            return;
        }
        String cin = etCin.getText().toString().trim().toUpperCase();
        String name = etCardName.getText().toString().trim();
        if (!cin.matches("^[A-Z]{1,2}[0-9]{5,8}$")) {
            Toast.makeText(this, R.string.err_invalid_cin, Toast.LENGTH_SHORT).show();
            return;
        }
        if (name.length() < 3) {
            Toast.makeText(this, R.string.err_invalid_card_name, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!hasPhoto(ivCard, cardUri) || !hasPhoto(ivSelfie, selfieUri)) {
            Toast.makeText(this, R.string.msg_verification_photos_missing, Toast.LENGTH_SHORT).show();
            return;
        }
        final Uri card = cardUri;
        final Uri selfie = selfieUri;
        busy = true;
        progress.setVisibility(View.VISIBLE);
        btnSend.setEnabled(false);
        // Lecture et compression des photos hors du thread principal.
        new Thread(() -> {
            try {
                byte[] cardBytes = ImageUtil.toJpeg(getContentResolver(), card);
                byte[] selfieBytes = ImageUtil.toJpeg(getContentResolver(), selfie);
                runOnUiThread(() -> viewModel.submitVerification(cin, name, cardBytes, selfieBytes));
            } catch (IOException | RuntimeException e) {
                runOnUiThread(() -> {
                    busy = false;
                    progress.setVisibility(View.GONE);
                    btnSend.setEnabled(true);
                    Toast.makeText(this, R.string.msg_image_unreadable, Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private boolean hasPhoto(ImageView view, Uri uri) {
        return uri != null && view.getDrawable() != null;
    }
}
