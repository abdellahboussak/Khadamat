/*
 * Projet : KHADAMAT
 * Fichier : NotificationAdapter.java
 * Description : Adaptateur RecyclerView des notifications (non lues en gras et encadrees)
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.example.khadamat.ui;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.khadamat.R;
import com.example.khadamat.core.Format;
import com.example.khadamat.data.remote.dto.BookingDtos.NotificationDto;

import java.util.ArrayList;
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.Holder> {

    public interface OnClick {
        void onClick(NotificationDto notification);
    }

    private final List<NotificationDto> data = new ArrayList<>();
    private final OnClick listener;

    public NotificationAdapter(OnClick listener) {
        this.listener = listener;
    }

    public void submit(List<NotificationDto> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        NotificationDto n = data.get(position);
        holder.tvTitle.setText(n.title);
        holder.tvTitle.setTypeface(null, n.read ? Typeface.NORMAL : Typeface.BOLD);
        holder.tvBody.setText(n.body);
        holder.tvDate.setText(Format.dateTime(n.createdAt));
        holder.root.setBackgroundResource(n.read ? R.drawable.card_background : R.drawable.card_selected);
        holder.itemView.setOnClickListener(v -> listener.onClick(n));
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final View root;
        final TextView tvTitle;
        final TextView tvBody;
        final TextView tvDate;

        Holder(@NonNull View itemView) {
            super(itemView);
            root = itemView.findViewById(R.id.notifRoot);
            tvTitle = itemView.findViewById(R.id.tvNotifTitle);
            tvBody = itemView.findViewById(R.id.tvNotifBody);
            tvDate = itemView.findViewById(R.id.tvNotifDate);
        }
    }
}
