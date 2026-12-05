/*
 * Projet : KHADAMAT
 * Fichier : ChatViewModel.java
 * Description : ViewModel de la messagerie d'une reservation (lecture incrementale par polling, envoi)
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.example.khadamat.viewmodel;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.data.remote.ApiResult;
import com.example.khadamat.data.remote.dto.ExtraDtos.MessageDto;

import java.util.ArrayList;
import java.util.List;

public class ChatViewModel extends ViewModel {

    public final MutableLiveData<List<MessageDto>> messages = new MutableLiveData<>(new ArrayList<>());
    public final MutableLiveData<Boolean> sending = new MutableLiveData<>(false);
    public final MutableLiveData<String> error = new MutableLiveData<>();

    private final List<MessageDto> all = new ArrayList<>();
    private long bookingId = -1;
    private long lastId = 0;
    private boolean polling = false;

    public void start(long id) {
        if (bookingId != id) {
            bookingId = id;
            all.clear();
            lastId = 0;
            messages.setValue(new ArrayList<>());
        }
        poll();
    }

    /** Demande uniquement les messages plus recents que le dernier recu ("afterId") : leger meme toutes les 5 s. */
    public void poll() {
        if (polling || bookingId < 0) {
            return;
        }
        polling = true;
        AppContainer.get().bookings.messages(bookingId, lastId, new ApiResult<List<MessageDto>>() {
            @Override
            public void onSuccess(List<MessageDto> data) {
                polling = false;
                merge(data);
            }

            @Override
            public void onError(String code) {
                polling = false;
                // Une erreur reseau ponctuelle pendant le polling ne doit pas deranger l'utilisateur.
                if (!"NETWORK_ERROR".equals(code)) {
                    error.setValue(code);
                }
            }
        });
    }

    public void send(String text) {
        if (Boolean.TRUE.equals(sending.getValue())) {
            return;
        }
        sending.setValue(true);
        AppContainer.get().bookings.sendMessage(bookingId, text, new ApiResult<MessageDto>() {
            @Override
            public void onSuccess(MessageDto data) {
                sending.setValue(false);
                if (data != null) {
                    List<MessageDto> one = new ArrayList<>();
                    one.add(data);
                    merge(one);
                }
            }

            @Override
            public void onError(String code) {
                sending.setValue(false);
                error.setValue(code);
            }
        });
    }

    private void merge(List<MessageDto> incoming) {
        if (incoming == null || incoming.isEmpty()) {
            return;
        }
        boolean changed = false;
        for (MessageDto m : incoming) {
            if (m.id != null && m.id > lastId) {   // les doublons (envoi + polling) sont ignores
                all.add(m);
                lastId = m.id;
                changed = true;
            }
        }
        if (changed) {
            messages.setValue(new ArrayList<>(all));
        }
    }

    public void clearError() {
        error.setValue(null);
    }
}
