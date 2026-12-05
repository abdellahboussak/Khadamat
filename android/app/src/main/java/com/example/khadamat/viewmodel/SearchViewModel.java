/*
 * Projet : KHADAMAT
 * Fichier : SearchViewModel.java
 * Description : ViewModel de la recherche : categorie, mot-cle, tri SmartMatch, position, assistant, pagination
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.viewmodel;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.data.remote.ApiResult;
import com.example.khadamat.data.remote.dto.CategoryDto;
import com.example.khadamat.data.remote.dto.ExtraDtos.AssistantResponse;
import com.example.khadamat.data.remote.dto.PageDto;
import com.example.khadamat.data.remote.dto.ProfessionalCardDto;
import com.example.khadamat.data.repository.CatalogRepository;

import java.util.ArrayList;
import java.util.List;

public class SearchViewModel extends ViewModel {

    private static final int PAGE_SIZE = 10;

    private final CatalogRepository repository = AppContainer.get().catalog;

    public final MutableLiveData<List<CategoryDto>> categories = new MutableLiveData<>();
    public final MutableLiveData<List<ProfessionalCardDto>> items = new MutableLiveData<>(new ArrayList<>());
    public final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    public final MutableLiveData<Boolean> hasMore = new MutableLiveData<>(false);
    public final MutableLiveData<String> error = new MutableLiveData<>();
    public final MutableLiveData<AssistantResponse> assistant = new MutableLiveData<>();

    private final List<ProfessionalCardDto> accumulated = new ArrayList<>();
    private Integer categoryId;
    private String query = "";
    private String sort = "smartmatch";
    private Double lat;
    private Double lng;
    private String wantedDate;
    private int nextPage = 0;
    private boolean searched = false;
    private int generation = 0; // ignore les reponses d'une recherche deja remplacee

    public Integer getCategoryId() { return categoryId; }
    public String getSort() { return sort; }
    public boolean hasPosition() { return lat != null && lng != null; }
    public Double getLat() { return lat; }
    public Double getLng() { return lng; }
    public boolean hasSearched() { return searched; }

    public void loadCategories() {
        if (categories.getValue() != null) {
            return;
        }
        repository.categories(new ApiResult<List<CategoryDto>>() {
            @Override
            public void onSuccess(List<CategoryDto> data) {
                categories.setValue(data);
            }

            @Override
            public void onError(String code) {
                error.setValue(code);
            }
        });
    }

    public void setCategory(Integer newCategoryId) {
        if (searched && java.util.Objects.equals(newCategoryId, categoryId)) {
            return;
        }
        categoryId = newCategoryId;
        reload();
    }

    public void setQuery(String newQuery) {
        query = newQuery == null ? "" : newQuery;
        reload();
    }

    public void setSort(String newSort) {
        if (searched && newSort.equals(sort)) {
            return;
        }
        sort = newSort;
        reload();
    }

    /** Position GPS de l'appareil : permet la distance et le critere SmartMatch "proximite". */
    public void setPosition(double newLat, double newLng) {
        lat = newLat;
        lng = newLng;
        reload();
    }

    /** Date souhaitee (ISO) suggeree par l'assistant : sert au critere "disponibilite" de SmartMatch. */
    public void setWantedDate(String isoDate) {
        wantedDate = isoDate;
    }

    public void reload() {
        searched = true;
        generation++;
        nextPage = 0;
        load();
    }

    public void loadMore() {
        if (!Boolean.TRUE.equals(loading.getValue()) && Boolean.TRUE.equals(hasMore.getValue())) {
            load();
        }
    }

    private void load() {
        loading.setValue(true);
        final int requestGeneration = generation;
        final boolean firstPage = nextPage == 0;
        String effectiveSort = ("distance".equals(sort) && !hasPosition()) ? "rating" : sort;
        repository.search(query, categoryId, effectiveSort, lat, lng, null, wantedDate, nextPage, PAGE_SIZE,
                new ApiResult<PageDto<ProfessionalCardDto>>() {
                    @Override
                    public void onSuccess(PageDto<ProfessionalCardDto> data) {
                        if (requestGeneration != generation) {
                            return;
                        }
                        if (firstPage) {
                            accumulated.clear();
                        }
                        if (data != null && data.content != null) {
                            accumulated.addAll(data.content);
                            hasMore.setValue(data.page + 1 < data.totalPages);
                        }
                        nextPage++;
                        items.setValue(new ArrayList<>(accumulated));
                        loading.setValue(false);
                    }

                    @Override
                    public void onError(String code) {
                        if (requestGeneration != generation) {
                            return;
                        }
                        loading.setValue(false);
                        error.setValue(code);
                    }
                });
    }

    /** Assistant : analyse la description du probleme, l'ecran applique ensuite la categorie et la date proposees. */
    public void analyze(String text) {
        repository.analyze(text, new ApiResult<AssistantResponse>() {
            @Override
            public void onSuccess(AssistantResponse data) {
                assistant.setValue(data);
            }

            @Override
            public void onError(String code) {
                error.setValue(code);
            }
        });
    }

    public void clearAssistant() {
        assistant.setValue(null);
    }

    public void clearError() {
        error.setValue(null);
    }
}
