/*
 * Projet : KHADAMAT
 * Fichier : BaseBookingListActivity.java
 * Description : Ecran de liste de reservations partage par le client et le professionnel (filtre par statut, pagination)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.core.Constants;
import com.example.khadamat.ui.BookingAdapter;
import com.example.khadamat.viewmodel.BookingListViewModel;

import java.util.Arrays;
import java.util.List;

public abstract class BaseBookingListActivity extends BaseActivity {

    private BookingListViewModel viewModel;
    private TextView tvEmpty;

    /** true : demandes recues (professionnel) ; false : mes reservations (client). */
    protected abstract boolean incoming();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AppContainer.get().session.isLoggedIn()) {
            goToLogin();
            return;
        }
        setContentView(R.layout.activity_booking_list);
        setupBottomNav(R.id.navBookings);

        TextView tvHint = findViewById(R.id.tvListHint);
        Spinner spinnerFilter = findViewById(R.id.spinnerFilter);
        ProgressBar progress = findViewById(R.id.progress);
        tvEmpty = findViewById(R.id.tvEmpty);
        Button btnLoadMore = findViewById(R.id.btnLoadMore);
        RecyclerView rv = findViewById(R.id.rvBookings);
        viewModel = new ViewModelProvider(this).get(BookingListViewModel.class);

        tvHint.setText(incoming() ? R.string.list_hint_incoming : R.string.list_hint_mine);
        tvEmpty.setText(R.string.list_empty);

        BookingAdapter adapter = new BookingAdapter(incoming(), booking -> {
            Intent intent = new Intent(this, BookingDetailActivity.class);
            intent.putExtra(Constants.EXTRA_BOOKING_ID, booking.id);
            startActivity(intent);
        });
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        List<String> filters = Arrays.asList(getString(R.string.filter_all), getString(R.string.filter_pending),
                getString(R.string.filter_accepted), getString(R.string.filter_completed),
                getString(R.string.filter_cancelled));
        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, filters);
        filterAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilter.setAdapter(filterAdapter);
        spinnerFilter.setSelection(viewModel.filterPosition, false);
        // Ecouteur ajoute apres setSelection : la restauration apres rotation ne relance pas le chargement.
        spinnerFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                viewModel.setFilter(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        viewModel.items.observe(this, list -> {
            adapter.submit(list);
            updateEmpty();
        });
        viewModel.loading.observe(this, loading -> {
            progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE);
            updateEmpty();
        });
        viewModel.hasMore.observe(this, more ->
                btnLoadMore.setVisibility(Boolean.TRUE.equals(more) ? View.VISIBLE : View.GONE));
        viewModel.error.observe(this, code -> {
            if (code != null) {
                viewModel.clearError();
                showError(code);
            }
        });
        btnLoadMore.setOnClickListener(v -> viewModel.loadMore());

        viewModel.init(incoming());
    }

    /** Retour depuis le detail d'une reservation : le statut a pu changer, on recharge. */
    @Override
    protected void onRestart() {
        super.onRestart();
        if (viewModel != null) {
            viewModel.reload();
        }
    }

    private void updateEmpty() {
        List<?> list = viewModel.items.getValue();
        boolean empty = list == null || list.isEmpty();
        boolean busy = Boolean.TRUE.equals(viewModel.loading.getValue());
        tvEmpty.setVisibility(empty && !busy ? View.VISIBLE : View.GONE);
    }
}
