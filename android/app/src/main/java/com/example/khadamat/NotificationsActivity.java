/*
 * Projet : KHADAMAT
 * Fichier : NotificationsActivity.java
 * Description : Liste des notifications de l'utilisateur ; un clic ouvre la reservation concernee
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.example.khadamat;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.core.Constants;
import com.example.khadamat.ui.NotificationAdapter;
import com.example.khadamat.viewmodel.NotificationsViewModel;

import java.util.List;

public class NotificationsActivity extends BaseActivity {

    private NotificationsViewModel viewModel;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AppContainer.get().session.isLoggedIn()) {
            goToLogin();
            return;
        }
        setContentView(R.layout.activity_notifications);
        setupBottomNav(R.id.navNotifications);

        Button btnMarkAll = findViewById(R.id.btnMarkAll);
        ProgressBar progress = findViewById(R.id.progress);
        tvEmpty = findViewById(R.id.tvEmpty);
        Button btnLoadMore = findViewById(R.id.btnLoadMore);
        RecyclerView rv = findViewById(R.id.rvNotifications);
        viewModel = new ViewModelProvider(this).get(NotificationsViewModel.class);

        NotificationAdapter adapter = new NotificationAdapter(n -> {
            viewModel.markRead(n);
            if (n.bookingId != null) {
                Intent intent = new Intent(this, BookingDetailActivity.class);
                intent.putExtra(Constants.EXTRA_BOOKING_ID, n.bookingId);
                startActivity(intent);
            }
        });
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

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
        btnMarkAll.setOnClickListener(v -> viewModel.markAllRead());
        btnLoadMore.setOnClickListener(v -> viewModel.loadMore());

        viewModel.reload();
    }

    private void updateEmpty() {
        List<?> list = viewModel.items.getValue();
        boolean empty = list == null || list.isEmpty();
        boolean busy = Boolean.TRUE.equals(viewModel.loading.getValue());
        tvEmpty.setVisibility(empty && !busy ? View.VISIBLE : View.GONE);
    }
}
