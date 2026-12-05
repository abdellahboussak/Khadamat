/*
 * Projet : KHADAMAT
 * Fichier : MyServiceAdapter.java
 * Description : Adaptateur RecyclerView des services du professionnel (interrupteur actif / inactif)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.khadamat.R;
import com.example.khadamat.core.CategoryArt;
import com.example.khadamat.core.Format;
import com.example.khadamat.data.remote.dto.ServiceDto;

import java.util.ArrayList;
import java.util.List;

public class MyServiceAdapter extends RecyclerView.Adapter<MyServiceAdapter.Holder> {

    public interface OnToggle {
        void onToggle(ServiceDto service, boolean active);
    }

    private final List<ServiceDto> data = new ArrayList<>();
    private final OnToggle listener;

    public MyServiceAdapter(OnToggle listener) {
        this.listener = listener;
    }

    public void submit(List<ServiceDto> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_my_service, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ServiceDto service = data.get(position);
        Context context = holder.itemView.getContext();

        holder.ivArt.setImageResource(CategoryArt.forName(service.categoryName));
        holder.tvTitle.setText(service.title);
        String price = service.priceMax == null || service.priceMax == service.priceMin
                ? context.getString(R.string.price_from_format, Format.money(service.priceMin))
                : context.getString(R.string.price_range_format,
                Format.money(service.priceMin), Format.money(service.priceMax));
        String category = service.categoryName == null ? "" : service.categoryName + " - ";
        holder.tvInfo.setText(category + price + " - "
                + context.getString(R.string.duration_format, service.durationMinutes));

        // On retire l'ecouteur avant de changer l'etat : sinon setChecked() declencherait un appel reseau.
        holder.switchActive.setOnCheckedChangeListener(null);
        holder.switchActive.setChecked(service.active);
        holder.switchActive.setOnCheckedChangeListener((button, checked) -> listener.onToggle(service, checked));
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView ivArt;
        final TextView tvTitle;
        final TextView tvInfo;
        final SwitchCompat switchActive;

        Holder(@NonNull View itemView) {
            super(itemView);
            ivArt = itemView.findViewById(R.id.ivServiceArt);
            tvTitle = itemView.findViewById(R.id.tvMyTitle);
            tvInfo = itemView.findViewById(R.id.tvMyInfo);
            switchActive = itemView.findViewById(R.id.switchActive);
        }
    }
}
