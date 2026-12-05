/*
 * Projet : KHADAMAT
 * Fichier : BookingAdapter.java
 * Description : Adaptateur RecyclerView des reservations (statut colore, interlocuteur, date, prix)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.khadamat.R;
import com.example.khadamat.core.Format;
import com.example.khadamat.core.StatusUi;
import com.example.khadamat.data.remote.dto.BookingDtos.BookingDto;

import java.util.ArrayList;
import java.util.List;

public class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.Holder> {

    public interface OnClick {
        void onClick(BookingDto booking);
    }

    private final List<BookingDto> data = new ArrayList<>();
    private final boolean incoming;
    private final OnClick listener;

    /** incoming = true : liste du professionnel (l'interlocuteur est un client). */
    public BookingAdapter(boolean incoming, OnClick listener) {
        this.incoming = incoming;
        this.listener = listener;
    }

    public void submit(List<BookingDto> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_booking, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        BookingDto b = data.get(position);
        Context context = holder.itemView.getContext();

        holder.tvStatus.setText(StatusUi.labelRes(b.status));
        holder.tvStatus.setTextColor(ContextCompat.getColor(context, StatusUi.colorRes(b.status)));
        holder.tvService.setText(b.serviceTitle);
        holder.tvWho.setText(context.getString(incoming ? R.string.client_label : R.string.professional_label,
                b.counterpartName));
        holder.tvWhen.setText(Format.dateTime(b.scheduledStart));
        if (b.finalPrice != null) {
            holder.tvPrice.setText(context.getString(R.string.price_final_format, Format.money(b.finalPrice)));
        } else if (b.estimatedPrice != null) {
            holder.tvPrice.setText(context.getString(R.string.price_estimated_format, Format.money(b.estimatedPrice)));
        } else {
            holder.tvPrice.setText("");
        }
        holder.itemView.setOnClickListener(v -> listener.onClick(b));
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView tvStatus;
        final TextView tvService;
        final TextView tvWho;
        final TextView tvWhen;
        final TextView tvPrice;

        Holder(@NonNull View itemView) {
            super(itemView);
            tvStatus = itemView.findViewById(R.id.tvBookingStatus);
            tvService = itemView.findViewById(R.id.tvBookingService);
            tvWho = itemView.findViewById(R.id.tvBookingWho);
            tvWhen = itemView.findViewById(R.id.tvBookingWhen);
            tvPrice = itemView.findViewById(R.id.tvBookingPrice);
        }
    }
}
