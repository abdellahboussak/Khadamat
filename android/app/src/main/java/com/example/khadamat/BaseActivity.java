/*
 * Projet : KHADAMAT
 * Fichier : BaseActivity.java
 * Description : Activite de base : navigation du bas, changement de langue, menu, badge de notifications, erreurs
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.os.LocaleListCompat;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.core.ErrorMapper;
import com.example.khadamat.data.remote.ApiResult;
import com.example.khadamat.data.remote.dto.BookingDtos.CountDto;

public abstract class BaseActivity extends AppCompatActivity {

    /** Rappel appele avec le texte saisi dans une boite de dialogue. */
    protected interface InputCallback {
        void onValue(String value);
    }

    private boolean hasBottomNav = false;

    /** Affiche le message correspondant au code d'erreur ; session expiree : retour a la connexion. */
    protected void showError(String code) {
        if ("UNAUTHORIZED".equals(code) || "INVALID_REFRESH_TOKEN".equals(code)) {
            Toast.makeText(this, R.string.err_unauthorized, Toast.LENGTH_LONG).show();
            goToLogin();
            return;
        }
        Toast.makeText(this, ErrorMapper.messageRes(code), Toast.LENGTH_LONG).show();
    }

    protected void goToLogin() {
        AppContainer.get().session.clear();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    protected boolean isProfessional() {
        return "PROFESSIONAL".equals(AppContainer.get().session.getRole());
    }

    protected void openBookings() {
        startActivity(new Intent(this, isProfessional() ? BookingConfirmationActivity.class : MyBookingsActivity.class));
    }

    // ------------------------------------------------------------ navigation du bas

    /** Active la barre (include view_bottom_nav) et met en evidence l'onglet courant. */
    protected void setupBottomNav(int selectedId) {
        int[] ids = {R.id.navHome, R.id.navBookings, R.id.navNotifications, R.id.navMore};
        hasBottomNav = true;
        for (int id : ids) {
            TextView item = findViewById(id);
            if (item == null) {
                hasBottomNav = false;
                return;
            }
            int color = ContextCompat.getColor(this, id == selectedId ? R.color.primary : R.color.nav_inactive);
            item.setTextColor(color);
            item.setCompoundDrawableTintList(ColorStateList.valueOf(color));
        }
        findViewById(R.id.navHome).setOnClickListener(v -> {
            if (selectedId != R.id.navHome) {
                Intent intent = new Intent(this, isProfessional() ? ProviderHomeActivity.class : ServiceSearchActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
            }
        });
        findViewById(R.id.navBookings).setOnClickListener(v -> {
            if (selectedId != R.id.navBookings) {
                openBookings();
            }
        });
        findViewById(R.id.navNotifications).setOnClickListener(v -> {
            if (selectedId != R.id.navNotifications) {
                startActivity(new Intent(this, NotificationsActivity.class));
            }
        });
        findViewById(R.id.navMore).setOnClickListener(v -> {
            if (selectedId != R.id.navMore) {
                startActivity(new Intent(this, ProfileActivity.class));
            }
        });
    }

    /** Langue de l'application (AppCompat 1.6) : Android recree l'ecran, et l'arabe passe en mise en page droite-gauche. */
    protected void showLanguageDialog() {
        String[] names = {"Français", "العربية"};
        String[] tags = {"fr", "ar"};
        new AlertDialog.Builder(this)
                .setTitle(R.string.more_language)
                .setItems(names, (dialog, which) ->
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tags[which])))
                .show();
    }

    protected void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_about_title)
                .setMessage(R.string.dialog_about_message)
                .setPositiveButton(R.string.btn_ok, null)
                .show();
    }

    protected void logout() {
        AppContainer.get().auth.logout();
        goToLogin();
    }

    // ------------------------------------------------------------ boites de dialogue

    /** Boite de dialogue avec un champ de saisie (prix, PIN, motif, CIN...). */
    protected void showInputDialog(int titleRes, int hintRes, int inputType, String prefill, InputCallback callback) {
        View view = getLayoutInflater().inflate(R.layout.dialog_input, null);
        EditText input = view.findViewById(R.id.etInput);
        input.setHint(hintRes);
        input.setInputType(inputType);
        input.setText(prefill == null ? "" : prefill);
        new AlertDialog.Builder(this)
                .setTitle(titleRes)
                .setView(view)
                .setPositiveButton(R.string.btn_confirm, (dialog, which) -> callback.onValue(input.getText().toString().trim()))
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    // ------------------------------------------------------------ badge de notifications

    @Override
    protected void onResume() {
        super.onResume();
        refreshUnreadBadge();
    }

    private void refreshUnreadBadge() {
        if (isFinishing() || !AppContainer.get().session.isLoggedIn()) {
            return;
        }
        AppContainer.get().notifications.unreadCount(new ApiResult<CountDto>() {
            @Override
            public void onSuccess(CountDto data) {
                if (isFinishing() || isDestroyed() || data == null) {
                    return;
                }
                if (hasBottomNav) {
                    TextView nav = findViewById(R.id.navNotifications);
                    if (nav != null) {
                        nav.setText(data.count > 0 ? getString(R.string.nav_notifications_count, (int) data.count)
                                : getString(R.string.nav_notifications));
                    }
                } else if (getSupportActionBar() != null) {
                    getSupportActionBar().setSubtitle(data.count > 0 ? getResources().getQuantityString(
                            R.plurals.unread_subtitle, (int) data.count, (int) data.count) : null);
                }
            }

            @Override
            public void onError(String code) {
                // le badge est facultatif : pas de message d'erreur
            }
        });
    }

    // ------------------------------------------------------------ menu de la barre d'action

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_notifications) {
            startActivity(new Intent(this, NotificationsActivity.class));
            return true;
        } else if (id == R.id.action_bookings) {
            openBookings();
            return true;
        } else if (id == R.id.action_about) {
            showAbout();
            return true;
        } else if (id == R.id.action_logout) {
            logout();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
