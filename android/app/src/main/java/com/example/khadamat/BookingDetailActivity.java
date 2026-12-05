/*
 * Projet : KHADAMAT
 * Fichier : BookingDetailActivity.java
 * Description : Detail d'une reservation : informations, PIN du client, actions selon le role et le statut
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.core.Constants;
import com.example.khadamat.core.Format;
import com.example.khadamat.core.StatusUi;
import com.example.khadamat.ui.ProfessionalAdapter;
import com.example.khadamat.data.remote.dto.BookingDtos.BookingDto;
import com.example.khadamat.viewmodel.BookingDetailViewModel;

public class BookingDetailActivity extends BaseActivity {

    private BookingDetailViewModel viewModel;
    private boolean professionalViewer;

    private TextView tvStatus, tvService, tvWhen, tvCounterpart, tvAddress, tvDescription, tvPrices, tvCancelInfo, tvPin;
    private View layoutPin;
    private Button btnPrimary, btnSecondary, btnContact, btnChat, btnReport;
    private TextView tvVerdict, tl1, tl2, tl3, tl4;
    private View layoutTimeline;
    private long currentBookingId;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AppContainer.get().session.isLoggedIn()) {
            goToLogin();
            return;
        }
        long bookingId = getIntent().getLongExtra(Constants.EXTRA_BOOKING_ID, -1);
        if (bookingId < 0) {
            finish();
            return;
        }
        setContentView(R.layout.activity_booking_detail);
        professionalViewer = "PROFESSIONAL".equals(AppContainer.get().session.getRole());

        tvStatus = findViewById(R.id.tvStatus);
        tvService = findViewById(R.id.tvService);
        tvWhen = findViewById(R.id.tvWhen);
        tvCounterpart = findViewById(R.id.tvCounterpart);
        tvAddress = findViewById(R.id.tvAddress);
        tvDescription = findViewById(R.id.tvDescription);
        tvPrices = findViewById(R.id.tvPrices);
        tvCancelInfo = findViewById(R.id.tvCancelInfo);
        tvPin = findViewById(R.id.tvPin);
        layoutPin = findViewById(R.id.layoutPin);
        btnPrimary = findViewById(R.id.btnPrimary);
        btnSecondary = findViewById(R.id.btnSecondary);
        btnContact = findViewById(R.id.btnContact);
        btnChat = findViewById(R.id.btnChat);
        btnReport = findViewById(R.id.btnReport);
        tvVerdict = findViewById(R.id.tvVerdict);
        layoutTimeline = findViewById(R.id.layoutTimeline);
        tl1 = findViewById(R.id.tl1);
        tl2 = findViewById(R.id.tl2);
        tl3 = findViewById(R.id.tl3);
        tl4 = findViewById(R.id.tl4);
        currentBookingId = bookingId;
        progress = findViewById(R.id.progress);
        viewModel = new ViewModelProvider(this).get(BookingDetailViewModel.class);

        viewModel.booking.observe(this, this::render);
        viewModel.loading.observe(this, loading -> {
            boolean busy = Boolean.TRUE.equals(loading);
            progress.setVisibility(busy ? View.VISIBLE : View.GONE);
            btnPrimary.setEnabled(!busy);
            btnSecondary.setEnabled(!busy);
        });
        viewModel.error.observe(this, code -> {
            if (code != null) {
                viewModel.clearError();
                showError(code);
            }
        });
        viewModel.message.observe(this, res -> {
            if (res != null) {
                viewModel.clearMessage();
                Toast.makeText(this, res, Toast.LENGTH_LONG).show();
            }
        });
        viewModel.load(bookingId);
    }

    private void render(BookingDto b) {
        if (b == null) {
            return;
        }
        tvStatus.setText(StatusUi.labelRes(b.status));
        tvStatus.setTextColor(ContextCompat.getColor(this, StatusUi.colorRes(b.status)));
        tvService.setText(b.serviceTitle);
        tvWhen.setText(getString(R.string.when_format, Format.dateTime(b.scheduledStart), b.durationMinutes));

        String who = getString(professionalViewer ? R.string.client_label : R.string.professional_label, b.counterpartName);
        if (b.counterpartPhone != null) {
            who += "\n" + getString(R.string.phone_format, b.counterpartPhone);
        }
        tvCounterpart.setText(who);
        tvAddress.setText(getString(R.string.address_format, b.address));

        if (b.description == null || b.description.isEmpty()) {
            tvDescription.setVisibility(View.GONE);
        } else {
            tvDescription.setVisibility(View.VISIBLE);
            tvDescription.setText(getString(R.string.problem_format, b.description));
        }

        StringBuilder prices = new StringBuilder();
        if (b.estimatedPrice != null) {
            prices.append(getString(R.string.price_estimated_format, Format.money(b.estimatedPrice)));
        }
        if (b.finalPrice != null) {
            prices.append("\n").append(getString(R.string.price_final_format, Format.money(b.finalPrice)));
        }
        tvPrices.setText(prices.toString());

        boolean cancelledOrRejected = "CANCELLED".equals(b.status) || "REJECTED".equals(b.status);
        if (cancelledOrRejected && b.cancelReason != null && !b.cancelReason.isEmpty()) {
            tvCancelInfo.setVisibility(View.VISIBLE);
            tvCancelInfo.setText("EXPIRED".equals(b.cancelReason) ? getString(R.string.cancel_expired)
                    : getString(R.string.cancel_reason_format, b.cancelReason));
        } else {
            tvCancelInfo.setVisibility(View.GONE);
        }

        // Le PIN n'est envoye par le serveur qu'au client, et seulement tant que la demande est "acceptee".
        if (b.startPin != null) {
            layoutPin.setVisibility(View.VISIBLE);
            tvPin.setText(b.startPin);
        } else {
            layoutPin.setVisibility(View.GONE);
        }
        configureContact(b.counterpartPhone);
        renderTimeline(b.status);
        ProfessionalAdapter.bindVerdict(tvVerdict, b.priceVerdict);
        boolean chatOpen = !"CANCELLED".equals(b.status) && !"REJECTED".equals(b.status);
        btnChat.setVisibility(chatOpen ? View.VISIBLE : View.GONE);
        btnChat.setOnClickListener(v -> {
            Intent intent = new Intent(this, ChatActivity.class);
            intent.putExtra(Constants.EXTRA_BOOKING_ID, currentBookingId);
            startActivity(intent);
        });
        btnReport.setOnClickListener(v -> askReport());
        configureActions(b);
    }

    /** Frise du deroulement : Demande > Acceptee > En cours > Terminee (masquee si annulee ou refusee). */
    private void renderTimeline(String status) {
        int step;
        switch (status) {
            case "ACCEPTED":
                step = 1;
                break;
            case "IN_PROGRESS":
                step = 2;
                break;
            case "COMPLETED":
                step = 3;
                break;
            case "PENDING":
                step = 0;
                break;
            default:
                layoutTimeline.setVisibility(View.GONE);
                return;
        }
        layoutTimeline.setVisibility(View.VISIBLE);
        TextView[] steps = {tl1, tl2, tl3, tl4};
        int[] labels = {R.string.tl_requested, R.string.tl_accepted, R.string.tl_in_progress, R.string.tl_completed};
        for (int i = 0; i < steps.length; i++) {
            steps[i].setText(getString(i <= step ? R.string.tl_done_format : R.string.tl_todo_format, getString(labels[i])));
            steps[i].setTextColor(ContextCompat.getColor(this, i <= step ? R.color.primary : R.color.nav_inactive));
            steps[i].setTypeface(null, i == step ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }
    }

    /** Signalement : motif a choisir, details facultatifs. Il vise toujours l'autre participant de la reservation. */
    private void askReport() {
        String[] labels = {getString(R.string.report_no_show), getString(R.string.report_bad_quality),
                getString(R.string.report_price_dispute), getString(R.string.report_inappropriate),
                getString(R.string.report_fraud), getString(R.string.report_other)};
        String[] codes = {"NO_SHOW", "BAD_QUALITY", "PRICE_DISPUTE", "INAPPROPRIATE", "FRAUD", "OTHER"};
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_report_title)
                .setItems(labels, (dialog, which) -> showInputDialog(R.string.dialog_report_details,
                        R.string.hint_report_details,
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
                        "", details -> viewModel.report(
                                "INAPPROPRIATE".equals(codes[which]) || "FRAUD".equals(codes[which]) ? "REPORT" : "COMPLAINT",
                                codes[which], details.isEmpty() ? null : details)))
                .show();
    }

    /** Le numero n'est envoye par le serveur qu'une fois la demande acceptee. PopupMenu : appeler ou copier. */
    private void configureContact(String phone) {
        if (phone == null || phone.isEmpty()) {
            btnContact.setVisibility(View.GONE);
            return;
        }
        btnContact.setVisibility(View.VISIBLE);
        btnContact.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, btnContact);
            popup.getMenuInflater().inflate(R.menu.menu_provider_popup, popup.getMenu());
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.popup_call) {
                    try {
                        // ACTION_DIAL ouvre simplement le composeur : aucune permission n'est necessaire.
                        startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone)));
                    } catch (android.content.ActivityNotFoundException e) {
                        Toast.makeText(this, R.string.err_no_dialer, Toast.LENGTH_SHORT).show();
                    }
                    return true;
                } else if (item.getItemId() == R.id.popup_copy) {
                    ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    clipboard.setPrimaryClip(ClipData.newPlainText("tel", phone));
                    Toast.makeText(this, R.string.msg_phone_copied, Toast.LENGTH_SHORT).show();
                    return true;
                }
                return false;
            });
            popup.show();
        });
    }

    private void configureActions(BookingDto b) {
        btnPrimary.setVisibility(View.GONE);
        btnSecondary.setVisibility(View.GONE);
        if (professionalViewer) {
            switch (b.status) {
                case "PENDING":
                    showButton(btnPrimary, R.string.btn_accept, v -> askAcceptPrice(b));
                    showButton(btnSecondary, R.string.btn_refuse, v -> askRejectReason());
                    break;
                case "ACCEPTED":
                    showButton(btnPrimary, R.string.btn_start_intervention, v -> askPin());
                    showButton(btnSecondary, R.string.btn_cancel_booking, v -> askCancelReason(true));
                    break;
                case "IN_PROGRESS":
                    showButton(btnPrimary, R.string.btn_complete, v -> confirmComplete());
                    break;
                default:
                    break;
            }
        } else {
            switch (b.status) {
                case "PENDING":
                    showButton(btnSecondary, R.string.btn_cancel_request, v -> askCancelReason(false));
                    break;
                case "ACCEPTED":
                    showButton(btnSecondary, R.string.btn_cancel_booking, v -> askCancelReason(true));
                    break;
                case "COMPLETED":
                    if (b.canReview) {
                        showButton(btnPrimary, R.string.btn_rate, v -> askReview());
                    }
                    break;
                default:
                    break;
            }
        }
    }

    private void showButton(Button button, int textRes, View.OnClickListener listener) {
        button.setText(textRes);
        button.setOnClickListener(listener);
        button.setVisibility(View.VISIBLE);
    }

    // ------------------------------------------------------------ dialogues d'action

    private void askAcceptPrice(BookingDto b) {
        String prefill = b.estimatedPrice == null ? "" : Format.money(b.estimatedPrice);
        showInputDialog(R.string.dialog_accept_title, R.string.hint_final_price,
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, prefill, value -> {
                    try {
                        double price = Double.parseDouble(value.replace(',', '.'));
                        if (price <= 0) {
                            throw new NumberFormatException();
                        }
                        viewModel.accept(price);
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, R.string.err_price_invalid, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void askRejectReason() {
        showInputDialog(R.string.dialog_reject_title, R.string.hint_reason_optional,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, "",
                value -> viewModel.reject(value.isEmpty() ? null : value));
    }

    /** Le motif est obligatoire pour annuler une reservation deja acceptee, facultatif pour une demande en attente. */
    private void askCancelReason(boolean reasonRequired) {
        showInputDialog(R.string.dialog_cancel_title,
                reasonRequired ? R.string.hint_reason_required : R.string.hint_reason_optional,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, "", value -> {
                    if (reasonRequired && value.isEmpty()) {
                        Toast.makeText(this, R.string.err_reason_required, Toast.LENGTH_SHORT).show();
                    } else {
                        viewModel.cancel(value.isEmpty() ? null : value);
                    }
                });
    }

    private void askPin() {
        showInputDialog(R.string.dialog_pin_title, R.string.hint_pin,
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD, "", value -> {
                    if (value.length() != 4) {
                        Toast.makeText(this, R.string.err_invalid_pin, Toast.LENGTH_SHORT).show();
                    } else {
                        viewModel.start(value);
                    }
                });
    }

    private void confirmComplete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_complete_title)
                .setMessage(R.string.dialog_complete_message)
                .setPositiveButton(R.string.btn_yes, (dialog, which) -> viewModel.complete())
                .setNegativeButton(R.string.btn_no, null)
                .show();
    }

    private void askReview() {
        View view = getLayoutInflater().inflate(R.layout.dialog_review, null);
        RatingBar ratingBar = view.findViewById(R.id.ratingBar);
        EditText etComment = view.findViewById(R.id.etComment);
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_review_title)
                .setView(view)
                .setPositiveButton(R.string.btn_send, (dialog, which) -> {
                    int rating = Math.max(1, Math.round(ratingBar.getRating()));
                    String comment = etComment.getText().toString().trim();
                    viewModel.review(rating, comment.isEmpty() ? null : comment);
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }
}
