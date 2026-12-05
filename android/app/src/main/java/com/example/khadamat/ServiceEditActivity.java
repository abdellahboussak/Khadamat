/*
 * Projet : KHADAMAT
 * Fichier : ServiceEditActivity.java
 * Description : Formulaire de creation d'un service par le professionnel
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.lifecycle.ViewModelProvider;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.data.remote.dto.CategoryDto;
import com.example.khadamat.data.remote.dto.ServiceRequest;
import com.example.khadamat.viewmodel.ProviderViewModel;

import java.util.ArrayList;
import java.util.List;

public class ServiceEditActivity extends BaseActivity {

    private ProviderViewModel viewModel;
    private Spinner spinnerCategory;
    private EditText etTitle, etDescription, etPriceMin, etPriceMax, etDuration;
    private ProgressBar progress;
    private Button btnSave;
    private final List<CategoryDto> categoryList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AppContainer.get().session.isLoggedIn()) {
            goToLogin();
            return;
        }
        setContentView(R.layout.activity_service_edit);

        spinnerCategory = findViewById(R.id.spinnerCategory);
        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        etPriceMin = findViewById(R.id.etPriceMin);
        etPriceMax = findViewById(R.id.etPriceMax);
        etDuration = findViewById(R.id.etDuration);
        progress = findViewById(R.id.progress);
        btnSave = findViewById(R.id.btnSave);
        viewModel = new ViewModelProvider(this).get(ProviderViewModel.class);

        viewModel.categories.observe(this, categories -> {
            if (categories == null) {
                return;
            }
            categoryList.clear();
            categoryList.addAll(categories);
            List<String> names = new ArrayList<>();
            for (CategoryDto c : categoryList) {
                names.add(c.nameFr);
            }
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerCategory.setAdapter(adapter);
        });
        viewModel.loading.observe(this, loading -> {
            boolean busy = Boolean.TRUE.equals(loading);
            progress.setVisibility(busy ? View.VISIBLE : View.GONE);
            btnSave.setEnabled(!busy);
        });
        viewModel.saved.observe(this, done -> {
            if (Boolean.TRUE.equals(done)) {
                viewModel.clearSaved();
                Toast.makeText(this, R.string.msg_service_saved, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        viewModel.error.observe(this, code -> {
            if (code != null) {
                viewModel.clearError();
                showError(code);
            }
        });

        btnSave.setOnClickListener(v -> save());
        viewModel.loadCategories();
    }

    private void save() {
        String title = etTitle.getText().toString().trim();
        String minText = etPriceMin.getText().toString().trim();
        String maxText = etPriceMax.getText().toString().trim();
        String durationText = etDuration.getText().toString().trim();
        int position = spinnerCategory.getSelectedItemPosition();

        if (categoryList.isEmpty() || position < 0 || position >= categoryList.size()) {
            Toast.makeText(this, R.string.err_category_invalid, Toast.LENGTH_SHORT).show();
            return;
        }
        if (title.isEmpty() || minText.isEmpty() || durationText.isEmpty()) {
            Toast.makeText(this, R.string.msg_fill_service, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            double min = Double.parseDouble(minText);
            Double max = maxText.isEmpty() ? null : Double.valueOf(maxText);
            int duration = Integer.parseInt(durationText);
            if (max != null && max < min) {
                Toast.makeText(this, R.string.err_price_range, Toast.LENGTH_SHORT).show();
                return;
            }
            String description = etDescription.getText().toString().trim();
            viewModel.createService(new ServiceRequest(categoryList.get(position).id, title,
                    description.isEmpty() ? null : description, min, max, duration));
        } catch (NumberFormatException e) {
            Toast.makeText(this, R.string.msg_fill_service, Toast.LENGTH_SHORT).show();
        }
    }
}
