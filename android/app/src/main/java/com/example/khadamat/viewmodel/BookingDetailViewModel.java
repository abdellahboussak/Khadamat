/*
 * Projet : KHADAMAT
 * Fichier : BookingDetailViewModel.java
 * Description : ViewModel du detail d'une reservation : chargement et actions (accepter, annuler, PIN, terminer, noter)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.viewmodel;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.khadamat.R;
import com.example.khadamat.core.AppContainer;
import com.example.khadamat.data.remote.ApiResult;
import com.example.khadamat.data.remote.dto.BookingDtos.BookingDto;
import com.example.khadamat.data.remote.dto.BookingDtos.ReviewDto;
import com.example.khadamat.data.remote.dto.ExtraDtos.ReportDto;
import com.example.khadamat.data.repository.BookingRepository;

public class BookingDetailViewModel extends ViewModel {

    private final BookingRepository repository = AppContainer.get().bookings;

    public final MutableLiveData<BookingDto> booking = new MutableLiveData<>();
    public final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    public final MutableLiveData<String> error = new MutableLiveData<>();
    /** Identifiant de ressource du message de reussite a afficher une fois (ex. "Demande acceptee"). */
    public final MutableLiveData<Integer> message = new MutableLiveData<>();

    private long bookingId = -1;

    public void load(long id) {
        if (bookingId == id && booking.getValue() != null) {
            return;
        }
        bookingId = id;
        refresh();
    }

    public void refresh() {
        loading.setValue(true);
        repository.get(bookingId, handler(0));
    }

    public void accept(double finalPrice) {
        loading.setValue(true);
        repository.accept(bookingId, finalPrice, handler(R.string.msg_booking_accepted));
    }

    public void reject(String reason) {
        loading.setValue(true);
        repository.reject(bookingId, reason, handler(R.string.msg_booking_rejected));
    }

    public void cancel(String reason) {
        loading.setValue(true);
        repository.cancel(bookingId, reason, handler(R.string.msg_booking_cancelled));
    }

    public void start(String pin) {
        loading.setValue(true);
        repository.start(bookingId, pin, handler(R.string.msg_booking_started));
    }

    public void complete() {
        loading.setValue(true);
        repository.complete(bookingId, handler(R.string.msg_booking_completed));
    }

    public void review(int rating, String comment) {
        loading.setValue(true);
        repository.review(bookingId, rating, comment, new ApiResult<ReviewDto>() {
            @Override
            public void onSuccess(ReviewDto data) {
                message.setValue(R.string.msg_review_sent);
                refresh(); // le bouton "Noter" disparait
            }

            @Override
            public void onError(String code) {
                loading.setValue(false);
                error.setValue(code);
                if ("REVIEW_ALREADY_EXISTS".equals(code)) {
                    refresh();
                }
            }
        });
    }

    public void report(String kind, String reason, String details) {
        repository.report(bookingId, kind, reason, details, new ApiResult<ReportDto>() {
            @Override
            public void onSuccess(ReportDto data) {
                message.setValue(R.string.msg_report_sent);
            }

            @Override
            public void onError(String code) {
                error.setValue(code);
            }
        });
    }

    private ApiResult<BookingDto> handler(final int successMessage) {
        return new ApiResult<BookingDto>() {
            @Override
            public void onSuccess(BookingDto data) {
                loading.setValue(false);
                booking.setValue(data);
                if (successMessage != 0) {
                    message.setValue(successMessage);
                }
            }

            @Override
            public void onError(String code) {
                loading.setValue(false);
                error.setValue(code);
                // Le statut a peut-etre change cote serveur (ex. annule par l'autre personne) : on recharge.
                if ("INVALID_STATUS_TRANSITION".equals(code) || "CONCURRENT_UPDATE".equals(code)
                        || "SLOT_UNAVAILABLE".equals(code)) {
                    repository.get(bookingId, new ApiResult<BookingDto>() {
                        @Override
                        public void onSuccess(BookingDto data) {
                            booking.setValue(data);
                        }

                        @Override
                        public void onError(String ignored) {
                        }
                    });
                }
            }
        };
    }

    public void clearError() {
        error.setValue(null);
    }

    public void clearMessage() {
        message.setValue(null);
    }
}
