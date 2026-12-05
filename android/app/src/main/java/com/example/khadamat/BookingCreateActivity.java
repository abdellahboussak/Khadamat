/*
 * Projet : KHADAMAT
 * Fichier : BookingCreateActivity.java
 * Description : Formulaire d'envoi d'une demande de reservation (adresse, description) avec confirmation
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.core.Constants;
import com.example.khadamat.core.ErrorMapper;
import com.example.khadamat.core.Format;
import com.example.khadamat.data.remote.dto.BookingDtos.AddressInput;
import com.example.khadamat.data.remote.dto.BookingDtos.BookingCreateRequest;
import com.example.khadamat.viewmodel.BookingCreateViewModel;

public class BookingCreateActivity extends BaseActivity {

    private BookingCreateViewModel viewModel;
    private EditText etLine1, etDistrict, etCity, etProblem;
    private Button btnConfirm;
    private ProgressBar progress;

    private long professionalId;
    private long serviceId;
    private String isoDate;
    private String time;
    private String serviceTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AppContainer.get().session.isLoggedIn()) {
            goToLogin();
            return;
        }
        Intent in = getIntent();
        professionalId = in.getLongExtra(Constants.EXTRA_PROFESSIONAL_ID, -1);
        serviceId = in.getLongExtra(Constants.EXTRA_SERVICE_ID, -1);
        isoDate = in.getStringExtra(Constants.EXTRA_DATE);
        time = in.getStringExtra(Constants.EXTRA_TIME);
        serviceTitle = in.getStringExtra(Constants.EXTRA_SERVICE_TITLE);
        double price = in.getDoubleExtra(Constants.EXTRA_PRICE, 0);
        if (professionalId < 0 || serviceId < 0 || isoDate == null || time == null) {
            finish();
            return;
        }
        setContentView(R.layout.activity_booking_create);

        ((TextView) findViewById(R.id.tvSummaryService)).setText(serviceTitle);
        ((TextView) findViewById(R.id.tvSummaryWhen)).setText(
                getString(R.string.when_short_format, Format.isoToDisplay(isoDate), time));
        ((TextView) findViewById(R.id.tvSummaryPrice)).setText(
                getString(R.string.price_estimated_format, Format.money(price)));
        etLine1 = findViewById(R.id.etLine1);
        etDistrict = findViewById(R.id.etDistrict);
        etCity = findViewById(R.id.etCityBooking);
        etProblem = findViewById(R.id.etProblem);
        btnConfirm = findViewById(R.id.btnConfirmBooking);
        progress = findViewById(R.id.progress);
        viewModel = new ViewModelProvider(this).get(BookingCreateViewModel.class);

        if (savedInstanceState == null) {
            String city = in.getStringExtra(Constants.EXTRA_CITY);
            etCity.setText(city == null ? "" : city);
        }

        viewModel.loading.observe(this, loading -> {
            boolean busy = Boolean.TRUE.equals(loading);
            progress.setVisibility(busy ? View.VISIBLE : View.GONE);
            btnConfirm.setEnabled(!busy);
        });
        viewModel.created.observe(this, booking -> {
            if (booking != null) {
                viewModel.clearCreated();
                Toast.makeText(this, R.string.msg_request_sent, Toast.LENGTH_LONG).show();
                startActivity(new Intent(this, MyBookingsActivity.class));
                finish();
            }
        });
        viewModel.error.observe(this, code -> {
            if (code != null) {
                viewModel.clearError();
                if ("UNAUTHORIZED".equals(code) || "INVALID_REFRESH_TOKEN".equals(code)) {
                    showError(code);
                    return;
                }
                Toast.makeText(this, ErrorMapper.messageRes(code), Toast.LENGTH_LONG).show();
                if ("SLOT_UNAVAILABLE".equals(code)) {
                    finish(); // retour a la fiche : la liste des creneaux sera rechargee
                }
            }
        });

        btnConfirm.setOnClickListener(v -> confirm());
    }

    private void confirm() {
        String line1 = etLine1.getText().toString().trim();
        String city = etCity.getText().toString().trim();
        if (line1.isEmpty() || city.isEmpty()) {
            Toast.makeText(this, R.string.msg_address_required, Toast.LENGTH_SHORT).show();
            return;
        }
        String district = etDistrict.getText().toString().trim();
        String problem = etProblem.getText().toString().trim();
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_request_title)
                .setMessage(getString(R.string.dialog_send_request_message, serviceTitle,
                        Format.isoToDisplay(isoDate), time))
                .setPositiveButton(R.string.btn_yes, (dialog, which) -> viewModel.create(new BookingCreateRequest(
                        professionalId, serviceId, isoDate, time, problem.isEmpty() ? null : problem,
                        new AddressInput(line1, district.isEmpty() ? null : district, city))))
                .setNegativeButton(R.string.btn_no, null)
                .show();
    }
}
