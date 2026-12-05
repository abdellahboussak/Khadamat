/*
 * Projet : KHADAMAT
 * Fichier : ProfessionalAdapter.java
 * Description : Adaptateur des professionnels : avatar, distance, note, verdict Prix juste, score SmartMatch
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.khadamat.R;
import com.example.khadamat.core.CategoryArt;
import com.example.khadamat.core.Format;
import com.example.khadamat.data.remote.dto.ProfessionalCardDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ProfessionalAdapter extends RecyclerView.Adapter<ProfessionalAdapter.Holder> {

    public interface OnClick {
        void onClick(ProfessionalCardDto card);
    }

    private static final int[] AVATAR_COLORS = {
            Color.parseColor("#0E7C66"), Color.parseColor("#1976D2"), Color.parseColor("#8E24AA"),
            Color.parseColor("#E65100"), Color.parseColor("#00838F"), Color.parseColor("#5D4037")};

    private final List<ProfessionalCardDto> data = new ArrayList<>();
    private final OnClick onClick;
    private final OnClick onWhy;

    public ProfessionalAdapter(OnClick onClick, OnClick onWhy) {
        this.onClick = onClick;
        this.onWhy = onWhy;
    }

    public void submit(List<ProfessionalCardDto> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        notifyDataSetChanged();
    }

    /** "Plomberie Benali" -> "PB". Utilise aussi par l'ecran de detail. */
    public static String initials(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "?";
        }
        String[] words = name.trim().split("\\s+");
        String first = words[0].substring(0, 1);
        String second = words.length > 1 ? words[1].substring(0, 1) : "";
        return (first + second).toUpperCase(Locale.getDefault());
    }

    public static int avatarColor(long id) {
        return AVATAR_COLORS[(int) (Math.abs(id) % AVATAR_COLORS.length)];
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_professional, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        ProfessionalCardDto c = data.get(position);
        Context context = h.itemView.getContext();

        if (c.categoryId != null) {
            // illustration du metier (plombier, electricien...) a la place des initiales
            ViewCompat.setBackgroundTintList(h.tvAvatar, null);
            h.tvAvatar.setBackgroundResource(CategoryArt.forId(c.categoryId));
            h.tvAvatar.setText("");
        } else {
            h.tvAvatar.setBackgroundResource(R.drawable.bg_avatar);
            h.tvAvatar.setText(initials(c.businessName));
            ViewCompat.setBackgroundTintList(h.tvAvatar, ColorStateList.valueOf(avatarColor(c.id == null ? 0 : c.id)));
        }
        h.tvName.setText(c.businessName);

        StringBuilder place = new StringBuilder(c.city == null ? "" : c.city);
        if (c.district != null && !c.district.isEmpty()) {
            place.append(" - ").append(c.district);
        }
        if (c.distanceKm != null) {
            place.append(" · ").append(context.getString(R.string.distance_format,
                    String.format(Locale.getDefault(), "%.1f", c.distanceKm)));
        }
        h.tvCity.setText(place.toString());

        String rating = c.ratingCount > 0
                ? context.getString(R.string.rating_format, String.format(Locale.getDefault(), "%.1f", c.ratingAvg), c.ratingCount)
                : context.getString(R.string.rating_none);
        h.tvRating.setText(rating + " · " + context.getString(R.string.completed_format, c.completedCount));

        h.tvPrice.setText(c.priceFrom == null ? "" : context.getString(R.string.price_from_format, Format.money(c.priceFrom)));
        bindVerdict(h.tvVerdict, c.priceVerdict);

        if (c.smartScore != null) {
            int percent = (int) Math.round(c.smartScore);
            h.tvScore.setVisibility(View.VISIBLE);
            h.tvScore.setText(context.getString(R.string.score_format, percent));
            int color = percent >= 80 ? R.color.verdict_good : percent >= 60 ? R.color.verdict_fair : R.color.verdict_high;
            ViewCompat.setBackgroundTintList(h.tvScore, ColorStateList.valueOf(ContextCompat.getColor(context, color)));
        } else {
            h.tvScore.setVisibility(View.GONE);
        }
        h.tvWhy.setVisibility(c.breakdown != null ? View.VISIBLE : View.GONE);
        h.tvWhy.setOnClickListener(v -> onWhy.onClick(c));
        h.itemView.setOnClickListener(v -> onClick.onClick(c));
    }

    /** GOOD / FAIR / HIGH -> etiquette coloree ; masquee si le serveur n'a pas de reference. */
    public static void bindVerdict(TextView view, String verdict) {
        if (verdict == null) {
            view.setVisibility(View.GONE);
            return;
        }
        int text;
        int color;
        switch (verdict) {
            case "GOOD":
                text = R.string.verdict_good;
                color = R.color.verdict_good;
                break;
            case "HIGH":
                text = R.string.verdict_high;
                color = R.color.verdict_high;
                break;
            default:
                text = R.string.verdict_fair;
                color = R.color.verdict_fair;
        }
        view.setVisibility(View.VISIBLE);
        view.setText(text);
        ViewCompat.setBackgroundTintList(view, ColorStateList.valueOf(ContextCompat.getColor(view.getContext(), color)));
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView tvAvatar, tvName, tvScore, tvCity, tvRating, tvPrice, tvVerdict, tvWhy;

        Holder(@NonNull View v) {
            super(v);
            tvAvatar = v.findViewById(R.id.tvAvatar);
            tvName = v.findViewById(R.id.tvName);
            tvScore = v.findViewById(R.id.tvScore);
            tvCity = v.findViewById(R.id.tvCity);
            tvRating = v.findViewById(R.id.tvRating);
            tvPrice = v.findViewById(R.id.tvPrice);
            tvVerdict = v.findViewById(R.id.tvVerdict);
            tvWhy = v.findViewById(R.id.tvWhy);
        }
    }
}
