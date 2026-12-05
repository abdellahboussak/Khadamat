/*
 * Projet : KHADAMAT
 * Fichier : ProfessionalDetailActivity.java
 * Description : Fiche d'un professionnel : services, choix de la date et creneaux libres
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.view.ViewCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.core.CategoryArt;
import com.example.khadamat.core.Constants;
import com.example.khadamat.core.Format;
import com.example.khadamat.data.remote.dto.BookingDtos.ReviewDto;
import com.example.khadamat.data.remote.dto.ProfessionalDetailDto;
import com.example.khadamat.data.remote.dto.ServiceDto;
import com.example.khadamat.ui.ProfessionalAdapter;
import com.example.khadamat.ui.ServiceAdapter;
import com.example.khadamat.viewmodel.DetailViewModel;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ProfessionalDetailActivity extends BaseActivity {

    private DetailViewModel viewModel;
    private ServiceAdapter adapter;
    private long professionalId;
    private ProfessionalDetailDto current;

    private TextView tvName, tvMeta, tvBio, tvSlotLabel, tvNoSlots, tvReviews;
    private TextView tvAvatar, tvStatRating, tvStatJobs, tvStatYears;
    private Button btnPickDate;
    private Spinner spinnerSlots;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AppContainer.get().session.isLoggedIn()) {
            goToLogin();
            return;
        }
        professionalId = getIntent().getLongExtra(Constants.EXTRA_PROFESSIONAL_ID, -1);
        if (professionalId < 0) {
            finish();
            return;
        }
        setContentView(R.layout.activity_professional_detail);

        tvName = findViewById(R.id.tvName);
        tvAvatar = findViewById(R.id.tvAvatar);
        tvStatRating = findViewById(R.id.tvStatRating);
        tvStatJobs = findViewById(R.id.tvStatJobs);
        tvStatYears = findViewById(R.id.tvStatYears);
        tvMeta = findViewById(R.id.tvMeta);
        tvBio = findViewById(R.id.tvBio);
        tvReviews = findViewById(R.id.tvReviews);
        tvSlotLabel = findViewById(R.id.tvSlotLabel);
        tvNoSlots = findViewById(R.id.tvNoSlots);
        btnPickDate = findViewById(R.id.btnPickDate);
        spinnerSlots = findViewById(R.id.spinnerSlots);
        progress = findViewById(R.id.progress);
        Button btnBook = findViewById(R.id.btnBook);
        RecyclerView rvServices = findViewById(R.id.rvServices);
        viewModel = new ViewModelProvider(this).get(DetailViewModel.class);

        adapter = new ServiceAdapter((position, service) -> {
            viewModel.selectedServicePosition = position;
            refreshSlots();
        });
        rvServices.setLayoutManager(new LinearLayoutManager(this));
        rvServices.setAdapter(adapter);

        viewModel.detail.observe(this, this::showDetail);
        viewModel.slots.observe(this, this::showSlots);
        viewModel.reviews.observe(this, this::showReviews);
        viewModel.loading.observe(this, loading ->
                progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.error.observe(this, code -> {
            if (code != null) {
                viewModel.clearError();
                showError(code);
            }
        });

        btnPickDate.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, day) -> {
                viewModel.selectedDate = Format.isoDate(year, month, day);
                btnPickDate.setText(getString(R.string.date_chosen, Format.isoToDisplay(viewModel.selectedDate)));
                refreshSlots();
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            dialog.show();
        });

        btnBook.setOnClickListener(v -> {
            if (viewModel.selectedServicePosition < 0 || current == null || current.services == null
                    || viewModel.selectedServicePosition >= current.services.size()) {
                Toast.makeText(this, R.string.msg_pick_service, Toast.LENGTH_SHORT).show();
            } else if (viewModel.selectedDate == null) {
                Toast.makeText(this, R.string.msg_select_date, Toast.LENGTH_SHORT).show();
            } else if (spinnerSlots.getVisibility() != View.VISIBLE || spinnerSlots.getSelectedItem() == null) {
                Toast.makeText(this, R.string.no_slots, Toast.LENGTH_SHORT).show();
            } else {
                ServiceDto service = current.services.get(viewModel.selectedServicePosition);
                Intent intent = new Intent(this, BookingCreateActivity.class);
                intent.putExtra(Constants.EXTRA_PROFESSIONAL_ID, professionalId);
                intent.putExtra(Constants.EXTRA_SERVICE_ID, service.id);
                intent.putExtra(Constants.EXTRA_SERVICE_TITLE, service.title);
                intent.putExtra(Constants.EXTRA_DATE, viewModel.selectedDate);
                intent.putExtra(Constants.EXTRA_TIME, spinnerSlots.getSelectedItem().toString());
                intent.putExtra(Constants.EXTRA_PRICE, service.priceMin);
                intent.putExtra(Constants.EXTRA_CITY, current.city);
                startActivity(intent);
            }
        });

        viewModel.loadDetail(professionalId);
        viewModel.loadReviews(professionalId);
    }

    /** Retour du formulaire de reservation : un creneau a pu etre pris entre-temps, on recharge la liste. */
    @Override
    protected void onRestart() {
        super.onRestart();
        refreshSlots();
    }

    private void showReviews(List<ReviewDto> reviews) {
        if (reviews == null || reviews.isEmpty()) {
            tvReviews.setVisibility(View.GONE);
            return;
        }
        StringBuilder text = new StringBuilder(getString(R.string.reviews_title));
        for (ReviewDto r : reviews) {
            text.append("\n").append(getString(R.string.review_line_format, r.rating, r.authorName,
                    r.comment == null ? "" : r.comment));
        }
        tvReviews.setText(text.toString());
        tvReviews.setVisibility(View.VISIBLE);
    }

    private void showDetail(ProfessionalDetailDto d) {
        if (d == null) {
            return;
        }
        current = d;
        if (d.services != null && !d.services.isEmpty()) {
            ViewCompat.setBackgroundTintList(tvAvatar, null);
            tvAvatar.setBackgroundResource(CategoryArt.forName(d.services.get(0).categoryName));
            tvAvatar.setText("");
        } else {
            tvAvatar.setText(ProfessionalAdapter.initials(d.businessName));
            ViewCompat.setBackgroundTintList(tvAvatar,
                    ColorStateList.valueOf(ProfessionalAdapter.avatarColor(d.id == null ? 0 : d.id)));
        }
        tvName.setText(d.businessName);
        StringBuilder meta = new StringBuilder(d.city == null ? "" : d.city);
        if (d.district != null && !d.district.isEmpty()) {
            meta.append(" - ").append(d.district);
        }
        if (d.verified) {
            meta.append("   ").append(getString(R.string.verified_badge));
        }
        tvMeta.setText(meta.toString());
        tvStatRating.setText(d.ratingCount > 0 ? getString(R.string.stat_rating,
                String.format(Locale.getDefault(), "%.1f", d.ratingAvg), d.ratingCount) : getString(R.string.rating_none));
        tvStatJobs.setText(getString(R.string.completed_format, d.completedCount));
        tvStatYears.setText(d.experienceYears > 0 ? getString(R.string.experience_format, d.experienceYears) : "");
        tvBio.setText(d.bio == null ? "" : d.bio);
        adapter.submit(d.services);
        adapter.setSelected(viewModel.selectedServicePosition);
        if (viewModel.selectedDate != null) {
            btnPickDate.setText(getString(R.string.date_chosen, Format.isoToDisplay(viewModel.selectedDate)));
        }
    }

    private void refreshSlots() {
        if (current == null || current.services == null || viewModel.selectedDate == null
                || viewModel.selectedServicePosition < 0
                || viewModel.selectedServicePosition >= current.services.size()) {
            return;
        }
        ServiceDto service = current.services.get(viewModel.selectedServicePosition);
        viewModel.loadSlots(professionalId, viewModel.selectedDate, service.id);
    }

    private void showSlots(List<String> slots) {
        if (slots == null) {
            spinnerSlots.setVisibility(View.GONE);
            tvSlotLabel.setVisibility(View.GONE);
            tvNoSlots.setVisibility(View.GONE);
        } else if (slots.isEmpty()) {
            spinnerSlots.setVisibility(View.GONE);
            tvSlotLabel.setVisibility(View.GONE);
            tvNoSlots.setVisibility(View.VISIBLE);
        } else {
            ArrayAdapter<String> slotAdapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_item, slots);
            slotAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerSlots.setAdapter(slotAdapter);
            spinnerSlots.setVisibility(View.VISIBLE);
            tvSlotLabel.setVisibility(View.VISIBLE);
            tvNoSlots.setVisibility(View.GONE);
        }
    }
}
