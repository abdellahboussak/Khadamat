/*
 * Projet : KHADAMAT
 * Fichier : ServiceAdapter.java
 * Description : Adaptateur RecyclerView des services d'un professionnel (avec selection)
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
import androidx.recyclerview.widget.RecyclerView;

import com.example.khadamat.R;
import com.example.khadamat.core.Format;
import com.example.khadamat.data.remote.dto.ServiceDto;

import java.util.ArrayList;
import java.util.List;

public class ServiceAdapter extends RecyclerView.Adapter<ServiceAdapter.Holder> {

    public interface OnSelect {
        void onSelect(int position, ServiceDto service);
    }

    private final List<ServiceDto> data = new ArrayList<>();
    private final OnSelect listener;
    private int selected = -1;

    public ServiceAdapter(OnSelect listener) {
        this.listener = listener;
    }

    public void submit(List<ServiceDto> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        notifyDataSetChanged();
    }

    public void setSelected(int position) {
        selected = position;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_service, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ServiceDto service = data.get(position);
        Context context = holder.itemView.getContext();

        holder.tvTitle.setText(service.title);
        String price;
        if (service.priceMax == null || service.priceMax == service.priceMin) {
            price = context.getString(R.string.price_from_format, Format.money(service.priceMin));
        } else {
            price = context.getString(R.string.price_range_format,
                    Format.money(service.priceMin), Format.money(service.priceMax));
        }
        holder.tvPrice.setText(price + " - " + context.getString(R.string.duration_format, service.durationMinutes));

        if (service.description == null || service.description.isEmpty()) {
            holder.tvDesc.setVisibility(View.GONE);
        } else {
            holder.tvDesc.setVisibility(View.VISIBLE);
            holder.tvDesc.setText(service.description);
        }
        holder.root.setBackgroundResource(position == selected
                ? R.drawable.card_selected : R.drawable.card_background);

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) {
                return;
            }
            selected = pos;
            notifyDataSetChanged();
            listener.onSelect(pos, data.get(pos));
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final View root;
        final TextView tvTitle;
        final TextView tvPrice;
        final TextView tvDesc;

        Holder(@NonNull View itemView) {
            super(itemView);
            root = itemView.findViewById(R.id.itemRoot);
            tvTitle = itemView.findViewById(R.id.tvServiceTitle);
            tvPrice = itemView.findViewById(R.id.tvServicePrice);
            tvDesc = itemView.findViewById(R.id.tvServiceDesc);
        }
    }
}
