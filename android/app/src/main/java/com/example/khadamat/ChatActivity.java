/*
 * Projet : KHADAMAT
 * Fichier : ChatActivity.java
 * Description : Discussion client / professionnel : lecture toutes les 5 secondes (polling) et envoi de messages
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.example.khadamat;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.core.Constants;
import com.example.khadamat.ui.MessageAdapter;
import com.example.khadamat.viewmodel.ChatViewModel;

import java.util.List;

public class ChatActivity extends BaseActivity {

    private static final long POLL_INTERVAL_MS = 5000;

    private ChatViewModel viewModel;
    private MessageAdapter adapter;
    private RecyclerView rv;
    private TextView tvEmpty;
    private long bookingId;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable pollTask = new Runnable() {
        @Override
        public void run() {
            viewModel.poll();
            handler.postDelayed(this, POLL_INTERVAL_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AppContainer.get().session.isLoggedIn()) {
            goToLogin();
            return;
        }
        bookingId = getIntent().getLongExtra(Constants.EXTRA_BOOKING_ID, -1);
        if (bookingId < 0) {
            finish();
            return;
        }
        setContentView(R.layout.activity_chat);

        rv = findViewById(R.id.rvMessages);
        tvEmpty = findViewById(R.id.tvChatEmpty);
        EditText etMessage = findViewById(R.id.etMessage);
        ImageButton btnSend = findViewById(R.id.btnSend);
        viewModel = new ViewModelProvider(this).get(ChatViewModel.class);

        adapter = new MessageAdapter();
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        rv.setLayoutManager(layoutManager);
        rv.setAdapter(adapter);

        viewModel.messages.observe(this, this::showMessages);
        viewModel.sending.observe(this, sending -> btnSend.setEnabled(!Boolean.TRUE.equals(sending)));
        viewModel.error.observe(this, code -> {
            if (code != null) {
                viewModel.clearError();
                showError(code);
            }
        });
        btnSend.setOnClickListener(v -> {
            String text = etMessage.getText().toString().trim();
            if (!text.isEmpty()) {
                viewModel.send(text);
                etMessage.setText("");
            }
        });
    }

    private void showMessages(List<com.example.khadamat.data.remote.dto.ExtraDtos.MessageDto> list) {
        adapter.submit(list);
        boolean empty = list == null || list.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (!empty) {
            rv.scrollToPosition(list.size() - 1);
        }
    }

    /** Le polling ne tourne que pendant que l'ecran est visible : pas de batterie ni de donnees gaspillees. */
    @Override
    protected void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.start(bookingId);
            handler.postDelayed(pollTask, POLL_INTERVAL_MS);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(pollTask);
    }
}
