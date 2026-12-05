/*
 * Projet : KHADAMAT
 * Fichier : MessageAdapter.java
 * Description : Adaptateur des bulles de message (moi a droite en vert, l'autre a gauche en blanc)
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.example.khadamat.ui;

import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.khadamat.R;
import com.example.khadamat.data.remote.dto.ExtraDtos.MessageDto;

import java.util.ArrayList;
import java.util.List;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.Holder> {

    private final List<MessageDto> data = new ArrayList<>();

    public void submit(List<MessageDto> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        MessageDto m = data.get(position);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) h.bubble.getLayoutParams();
        lp.gravity = m.mine ? Gravity.END : Gravity.START;
        h.bubble.setLayoutParams(lp);

        int background = ContextCompat.getColor(h.itemView.getContext(), m.mine ? R.color.primary : R.color.white);
        int text = ContextCompat.getColor(h.itemView.getContext(), m.mine ? R.color.white : R.color.text_primary);
        ViewCompat.setBackgroundTintList(h.bubble, ColorStateList.valueOf(background));
        h.tvBody.setTextColor(text);
        h.tvTime.setTextColor(text);
        h.tvBody.setText(m.body);
        h.tvTime.setText(m.sentAt != null && m.sentAt.length() >= 16 ? m.sentAt.substring(11, 16) : "");
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final View bubble;
        final TextView tvBody;
        final TextView tvTime;

        Holder(@NonNull View v) {
            super(v);
            bubble = v.findViewById(R.id.bubble);
            tvBody = v.findViewById(R.id.tvBody);
            tvTime = v.findViewById(R.id.tvTime);
        }
    }
}
