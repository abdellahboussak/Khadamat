/*
 * Projet : KHADAMAT
 * Fichier : ProfileActivity.java
 * Description : Ecran Profil : identite, explication SmartMatch, compte, langue, a propos et deconnexion
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.core.SessionManager;
import com.example.khadamat.ui.ProfessionalAdapter;

public class ProfileActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AppContainer.get().session.isLoggedIn()) {
            goToLogin();
            return;
        }
        setContentView(R.layout.activity_profile);
        setupBottomNav(R.id.navMore);

        SessionManager session = AppContainer.get().session;
        String name = session.getFirstName() == null ? "" : session.getFirstName();
        ((TextView) findViewById(R.id.tvAvatar)).setText(ProfessionalAdapter.initials(name));
        ((TextView) findViewById(R.id.tvName)).setText(name);
        ((TextView) findViewById(R.id.tvEmail)).setText(session.getEmail());
        ((TextView) findViewById(R.id.tvRole)).setText(isProfessional() ? R.string.role_prestataire : R.string.role_client);

        findViewById(R.id.cardHow).setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(R.string.profile_how_title)
                .setMessage(R.string.profile_how_message)
                .setPositiveButton(R.string.btn_ok, null)
                .show());

        LinearLayout account = findViewById(R.id.llAccount);
        addRow(account, R.drawable.ic_list, isProfessional() ? R.string.profile_incoming : R.string.menu_bookings,
                false, false, v -> openBookings());
        addRow(account, R.drawable.ic_bell, R.string.menu_notifications, false, true,
                v -> startActivity(new Intent(this, NotificationsActivity.class)));

        LinearLayout prefs = findViewById(R.id.llPrefs);
        addRow(prefs, R.drawable.ic_language, R.string.more_language, false, false, v -> showLanguageDialog());
        addRow(prefs, R.drawable.ic_info, R.string.menu_about, false, false, v -> showAbout());
        addRow(prefs, R.drawable.ic_logout, R.string.menu_logout, true, true, v -> logout());
    }

    /** Ajoute une ligne "icone + texte + fleche" ; la ligne de deconnexion est en rouge. */
    private void addRow(LinearLayout parent, int iconRes, int labelRes, boolean danger, boolean last,
                        View.OnClickListener listener) {
        View row = getLayoutInflater().inflate(R.layout.item_profile_row, parent, false);
        ImageView icon = row.findViewById(R.id.ivIcon);
        TextView label = row.findViewById(R.id.tvLabel);
        icon.setImageResource(iconRes);
        label.setText(labelRes);
        if (danger) {
            icon.setBackgroundResource(R.drawable.bg_icon_circle_red);
            icon.setColorFilter(ContextCompat.getColor(this, R.color.error));
            label.setTextColor(ContextCompat.getColor(this, R.color.error));
        }
        row.findViewById(R.id.divider).setVisibility(last ? View.GONE : View.VISIBLE);
        row.setOnClickListener(listener);
        parent.addView(row);
    }
}
