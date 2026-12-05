/*
 * Projet : KHADAMAT
 * Fichier : ProviderHomeActivity.java
 * Description : Accueil professionnel : statistiques, verification, position GPS, services et activation
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.core.CategoryArt;
import com.example.khadamat.core.LocationHelper;
import com.example.khadamat.data.remote.dto.ProfessionalDetailDto;
import com.example.khadamat.data.remote.dto.ServiceDto;
import com.example.khadamat.ui.MyServiceAdapter;
import com.example.khadamat.viewmodel.ProviderViewModel;

import java.util.Locale;

public class ProviderHomeActivity extends BaseActivity {

    private ProviderViewModel viewModel;
    private MyServiceAdapter adapter;
    private TextView tvVisibility, tvEmpty, tvStatServices, tvStatRating, tvStatJobs;
    private ProgressBar progress;
    private Button btnVerify, btnLocation;
    private ActivityResultLauncher<String[]> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AppContainer.get().session.isLoggedIn()) {
            goToLogin();
            return;
        }
        setContentView(R.layout.activity_provider_home);
        setupBottomNav(R.id.navHome);

        TextView tvWelcome = findViewById(R.id.tvProviderWelcome);
        tvVisibility = findViewById(R.id.tvVisibility);
        tvStatServices = findViewById(R.id.tvStatServices);
        tvStatRating = findViewById(R.id.tvStatRating);
        tvStatJobs = findViewById(R.id.tvStatJobs);
        tvEmpty = findViewById(R.id.tvEmpty);
        progress = findViewById(R.id.progress);
        btnVerify = findViewById(R.id.btnVerify);
        btnLocation = findViewById(R.id.btnLocation);
        RecyclerView rv = findViewById(R.id.rvMyServices);
        Button btnAdd = findViewById(R.id.btnAddService);
        viewModel = new ViewModelProvider(this).get(ProviderViewModel.class);

        tvWelcome.setText(getString(R.string.welcome_hello, AppContainer.get().session.getFirstName()));

        permissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
            if (LocationHelper.hasPermission(this)) {
                saveCurrentLocation();
            } else {
                Toast.makeText(this, R.string.msg_location_denied, Toast.LENGTH_LONG).show();
            }
        });

        adapter = new MyServiceAdapter((service, active) -> viewModel.setActive(service.id, active));
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        viewModel.profile.observe(this, this::showProfile);
        viewModel.loading.observe(this, loading ->
                progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.error.observe(this, code -> {
            if (code != null) {
                viewModel.clearError();
                showError(code);
            }
        });
        viewModel.verificationSent.observe(this, sent -> {
            if (Boolean.TRUE.equals(sent)) {
                viewModel.clearVerificationSent();
                Toast.makeText(this, R.string.msg_verification_sent, Toast.LENGTH_LONG).show();
            }
        });
        viewModel.locationSaved.observe(this, saved -> {
            if (Boolean.TRUE.equals(saved)) {
                viewModel.clearLocationSaved();
                Toast.makeText(this, R.string.msg_location_saved, Toast.LENGTH_LONG).show();
            }
        });

        findViewById(R.id.cardRequests).setOnClickListener(v -> openBookings());
        findViewById(R.id.cardAlerts).setOnClickListener(v ->
                startActivity(new Intent(this, NotificationsActivity.class)));
        btnAdd.setOnClickListener(v -> startActivity(new Intent(this, ServiceEditActivity.class)));
        btnVerify.setOnClickListener(v -> startActivity(new Intent(this, VerificationActivity.class)));
        btnLocation.setOnClickListener(v -> {
            if (LocationHelper.hasPermission(this)) {
                saveCurrentLocation();
            } else {
                permissionLauncher.launch(LocationHelper.PERMISSIONS);
            }
        });
    }

    private void showProfile(ProfessionalDetailDto profile) {
        if (profile == null) {
            return;
        }
        adapter.submit(profile.services);
        ((ImageView) findViewById(R.id.ivProviderArt)).setImageResource(
                profile.services != null && !profile.services.isEmpty()
                        ? CategoryArt.forName(profile.services.get(0).categoryName) : R.drawable.ill_all);
        boolean noServices = profile.services == null || profile.services.isEmpty();
        tvEmpty.setVisibility(noServices ? View.VISIBLE : View.GONE);

        int activeCount = 0;
        if (profile.services != null) {
            for (ServiceDto s : profile.services) {
                if (s.active) {
                    activeCount++;
                }
            }
        }
        tvStatServices.setText(getString(R.string.stat_services, activeCount));
        tvStatRating.setText(profile.ratingCount > 0 ? getString(R.string.stat_rating,
                String.format(Locale.getDefault(), "%.1f", profile.ratingAvg), profile.ratingCount)
                : getString(R.string.rating_none));
        tvStatJobs.setText(getString(R.string.completed_format, profile.completedCount));

        int visibilityText;
        boolean canVerify = false;
        if ("VERIFIED".equals(profile.verificationStatus)) {
            visibilityText = R.string.provider_visible;
        } else if ("PENDING".equals(profile.verificationStatus)) {
            visibilityText = R.string.provider_pending;
        } else if ("REJECTED".equals(profile.verificationStatus)) {
            visibilityText = R.string.provider_rejected;
            canVerify = true;
        } else {
            visibilityText = R.string.provider_not_visible;
            canVerify = true;
        }
        tvVisibility.setText(visibilityText);
        btnVerify.setVisibility(canVerify ? View.VISIBLE : View.GONE);
        btnLocation.setText(profile.latitude != null ? R.string.btn_update_location : R.string.btn_set_location);
    }

    private void saveCurrentLocation() {
        ProfessionalDetailDto profile = viewModel.profile.getValue();
        if (profile == null) {
            return; // profil pas encore charge : l'utilisateur peut reessayer dans un instant
        }
        Toast.makeText(this, R.string.msg_locating, Toast.LENGTH_SHORT).show();
        LocationHelper.requestOnce(this, new LocationHelper.Callback() {
            @Override
            public void onLocation(double lat, double lng) {
                if (!isFinishing() && !isDestroyed()) {
                    viewModel.saveLocation(profile, lat, lng);
                }
            }

            @Override
            public void onUnavailable() {
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(ProviderHomeActivity.this, R.string.msg_location_unavailable, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.loadProfile(); // rafraichit apres l'ajout d'un service
        }
    }
}
