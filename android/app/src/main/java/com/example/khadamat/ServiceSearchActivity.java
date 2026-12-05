/*
 * Projet : KHADAMAT
 * Fichier : ServiceSearchActivity.java
 * Description : Accueil client : assistant de diagnostic, categories, tri SmartMatch explicable, position et liste paginee
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat;

import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.core.CategoryArt;
import com.example.khadamat.core.Constants;
import com.example.khadamat.core.Format;
import com.example.khadamat.core.LocationHelper;
import com.example.khadamat.data.remote.dto.CategoryDto;
import com.example.khadamat.data.remote.dto.ProfessionalCardDto;
import com.example.khadamat.ui.ProfessionalAdapter;
import com.example.khadamat.viewmodel.SearchViewModel;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.List;
import java.util.Locale;

public class ServiceSearchActivity extends BaseActivity {

    private SearchViewModel viewModel;
    private ProfessionalAdapter adapter;
    private LinearLayout llCategories;
    private ChipGroup chipsSort;
    private EditText etAssistant;
    private TextView tvAssistantHint;
    private TextView tvEmpty;
    private Button btnLoadMore;
    private Button btnLocate;
    private ProgressBar progress;
    private ActivityResultLauncher<String[]> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AppContainer.get().session.isLoggedIn()) {
            goToLogin();
            return;
        }
        setContentView(R.layout.activity_service_search);
        setupBottomNav(R.id.navHome);

        TextView tvWelcome = findViewById(R.id.tvWelcome);
        etAssistant = findViewById(R.id.etAssistant);
        tvAssistantHint = findViewById(R.id.tvAssistantHint);
        llCategories = findViewById(R.id.llCategories);
        chipsSort = findViewById(R.id.chipsSort);
        btnLocate = findViewById(R.id.btnLocate);
        Button btnAssistant = findViewById(R.id.btnAssistant);
        progress = findViewById(R.id.progress);
        tvEmpty = findViewById(R.id.tvEmpty);
        btnLoadMore = findViewById(R.id.btnLoadMore);
        RecyclerView rv = findViewById(R.id.rvProfessionals);
        viewModel = new ViewModelProvider(this).get(SearchViewModel.class);

        tvWelcome.setText(getString(R.string.welcome_hello, AppContainer.get().session.getFirstName()));

        // La permission de localisation n'est demandee que si l'utilisateur touche "Autour de moi".
        permissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
            if (LocationHelper.hasPermission(this)) {
                fetchLocation();
            } else {
                Toast.makeText(this, R.string.msg_location_denied, Toast.LENGTH_LONG).show();
            }
        });

        adapter = new ProfessionalAdapter(card -> {
            Intent intent = new Intent(this, ProfessionalDetailActivity.class);
            intent.putExtra(Constants.EXTRA_PROFESSIONAL_ID, card.id);
            startActivity(intent);
        }, this::showScoreDialog);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        buildSortChips();
        if (viewModel.hasPosition()) {
            btnLocate.setText(R.string.btn_located);
        }

        viewModel.categories.observe(this, this::showCategories);
        viewModel.items.observe(this, list -> {
            adapter.submit(list);
            updateEmptyState();
        });
        viewModel.loading.observe(this, loading -> {
            progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE);
            updateEmptyState();
        });
        viewModel.hasMore.observe(this, more -> btnLoadMore.setVisibility(Boolean.TRUE.equals(more) ? View.VISIBLE : View.GONE));
        viewModel.error.observe(this, code -> {
            if (code != null) {
                viewModel.clearError();
                showError(code);
            }
        });
        viewModel.assistant.observe(this, result -> {
            if (result == null) {
                return;
            }
            viewModel.clearAssistant();
            if (result.categoryId != null) {
                boolean sameCategory = result.categoryId.equals(viewModel.getCategoryId());
                viewModel.setWantedDate(result.date);
                StringBuilder hint = new StringBuilder(getString(R.string.assistant_found, result.categoryName));
                if (result.date != null) {
                    hint.append(" · ").append(Format.isoToDisplay(result.date));
                }
                if (result.urgent) {
                    hint.append(" · ").append(getString(R.string.assistant_urgent));
                }
                tvAssistantHint.setText(hint.toString());
                tvAssistantHint.setVisibility(View.VISIBLE);
                selectCategory(result.categoryId);
                if (sameCategory) {
                    viewModel.reload(); // la categorie ne change pas, mais la date souhaitee oui
                }
            } else {
                tvAssistantHint.setText(R.string.assistant_none);
                tvAssistantHint.setVisibility(View.VISIBLE);
                viewModel.setQuery(etAssistant.getText().toString().trim());
            }
        });

        btnAssistant.setOnClickListener(v -> askAssistant());
        etAssistant.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                askAssistant();
                return true;
            }
            return false;
        });
        btnLocate.setOnClickListener(v -> {
            if (LocationHelper.hasPermission(this)) {
                fetchLocation();
            } else {
                permissionLauncher.launch(LocationHelper.PERMISSIONS);
            }
        });
        btnLoadMore.setOnClickListener(v -> viewModel.loadMore());

        viewModel.loadCategories();
        if (!viewModel.hasSearched()) {
            viewModel.reload(); // premiere ouverture : tous les professionnels, classes par SmartMatch
        }
    }

    // ------------------------------------------------------------ puces (categories et tri)

    private Chip newChip(ViewGroup parent, String text, Object tag) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_choice, parent, false);
        chip.setId(View.generateViewId());
        chip.setText(text);
        chip.setTag(tag);
        return chip;
    }

    private void buildSortChips() {
        String[] tags = {"smartmatch", "rating", "distance", "price"};
        int[] labels = {R.string.sort_smartmatch, R.string.sort_rating, R.string.sort_distance, R.string.sort_price};
        chipsSort.setOnCheckedStateChangeListener(null);
        chipsSort.removeAllViews();
        for (int i = 0; i < tags.length; i++) {
            Chip chip = newChip(chipsSort, getString(labels[i]), tags[i]);
            chipsSort.addView(chip);
            if (tags[i].equals(viewModel.getSort())) {
                chipsSort.check(chip.getId());
            }
        }
        // Ecouteur ajoute apres le choix initial : la restauration apres rotation ne relance pas la recherche.
        chipsSort.setOnCheckedStateChangeListener((group, ids) -> {
            if (!ids.isEmpty()) {
                Chip chip = group.findViewById(ids.get(0));
                viewModel.setSort((String) chip.getTag());
            }
        });
    }

    private void showCategories(List<CategoryDto> categories) {
        if (categories == null) {
            return;
        }
        boolean arabic = "ar".equals(Locale.getDefault().getLanguage());
        llCategories.removeAllViews();
        addTile(null, getString(R.string.cat_all), R.drawable.ill_all);
        for (CategoryDto c : categories) {
            String label = arabic && c.nameAr != null && !c.nameAr.isEmpty() ? c.nameAr : c.nameFr;
            addTile(c.id, label, CategoryArt.forName(c.nameFr));
        }
        markSelectedTile(viewModel.getCategoryId());
    }

    /** Une carte avec l'illustration du metier ; le toucher filtre la liste. */
    private void addTile(Integer categoryId, String label, int art) {
        View tile = getLayoutInflater().inflate(R.layout.item_category_tile, llCategories, false);
        ((ImageView) tile.findViewById(R.id.ivCategory)).setImageResource(art);
        ((TextView) tile.findViewById(R.id.tvCategory)).setText(label);
        tile.setTag(categoryId == null ? Integer.valueOf(0) : categoryId);
        tile.setOnClickListener(v -> {
            int id = (Integer) v.getTag();
            Integer wanted = id == 0 ? null : id;
            markSelectedTile(wanted);
            viewModel.setCategory(wanted);
        });
        llCategories.addView(tile);
    }

    private void markSelectedTile(Integer categoryId) {
        int wanted = categoryId == null ? 0 : categoryId;
        for (int i = 0; i < llCategories.getChildCount(); i++) {
            View tile = llCategories.getChildAt(i);
            tile.setSelected(((Integer) tile.getTag()) == wanted);
        }
    }

    private void selectCategory(int categoryId) {
        markSelectedTile(categoryId);
        viewModel.setCategory(categoryId);
    }

    // ------------------------------------------------------------ assistant et position

    private void askAssistant() {
        String text = etAssistant.getText().toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(this, R.string.assistant_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        viewModel.analyze(text);
    }

    private void fetchLocation() {
        Toast.makeText(this, R.string.msg_locating, Toast.LENGTH_SHORT).show();
        LocationHelper.requestOnce(this, new LocationHelper.Callback() {
            @Override
            public void onLocation(double lat, double lng) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                btnLocate.setText(R.string.btn_located);
                viewModel.setPosition(lat, lng);
                boolean inMorocco = lat > 20 && lat < 37 && lng > -18 && lng < 0;
                Toast.makeText(ServiceSearchActivity.this,
                        inMorocco ? R.string.msg_located : R.string.msg_position_outside_morocco,
                        inMorocco ? Toast.LENGTH_SHORT : Toast.LENGTH_LONG).show();
            }

            @Override
            public void onUnavailable() {
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(ServiceSearchActivity.this, R.string.msg_location_unavailable, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    /** "Pourquoi ce professionnel ?" : les 5 criteres du score SmartMatch avec leurs points. */
    private void showScoreDialog(ProfessionalCardDto card) {
        if (card.breakdown == null) {
            return;
        }
        View view = getLayoutInflater().inflate(R.layout.dialog_score, null);
        ProfessionalCardDto.Breakdown b = card.breakdown;
        ((TextView) view.findViewById(R.id.tvScoreTotal)).setText(getString(R.string.score_format, (int) Math.round(b.total)));
        bindScore(view, R.id.tvScoreDistance, R.id.pbDistance, R.string.score_distance, b.distance, 30);
        bindScore(view, R.id.tvScoreAvailability, R.id.pbAvailability, R.string.score_availability, b.availability, 20);
        bindScore(view, R.id.tvScoreRating, R.id.pbRating, R.string.score_rating, b.rating, 25);
        bindScore(view, R.id.tvScorePrice, R.id.pbPrice, R.string.score_price, b.price, 15);
        bindScore(view, R.id.tvScoreExperience, R.id.pbExperience, R.string.score_experience, b.experience, 10);
        new AlertDialog.Builder(this)
                .setTitle(card.businessName)
                .setView(view)
                .setPositiveButton(R.string.btn_ok, null)
                .show();
    }

    private void bindScore(View root, int labelId, int barId, int nameRes, double value, int max) {
        ((TextView) root.findViewById(labelId)).setText(getString(R.string.score_line_format, getString(nameRes),
                String.format(Locale.getDefault(), "%.1f", value), max));
        ((ProgressBar) root.findViewById(barId)).setProgress((int) Math.round(100.0 * value / max));
    }

    private void updateEmptyState() {
        List<?> list = viewModel.items.getValue();
        boolean empty = list == null || list.isEmpty();
        boolean busy = Boolean.TRUE.equals(viewModel.loading.getValue());
        tvEmpty.setVisibility(empty && !busy ? View.VISIBLE : View.GONE);
    }
}
