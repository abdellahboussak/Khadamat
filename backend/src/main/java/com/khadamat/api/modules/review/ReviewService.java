/*
 * Projet : KHADAMAT
 * Fichier : ReviewService.java
 * Description : Regles metier des evaluations : termine, une seule fois, moyenne recalculee
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.review;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.common.PageResponse;
import com.khadamat.api.modules.booking.Booking;
import com.khadamat.api.modules.booking.BookingRepository;
import com.khadamat.api.modules.booking.BookingStatus;
import com.khadamat.api.modules.notification.NotificationService;
import com.khadamat.api.modules.professional.ProfessionalRepository;
import com.khadamat.api.modules.review.ReviewDtos.ReviewRequest;
import com.khadamat.api.modules.review.ReviewDtos.ReviewResponse;
import com.khadamat.api.modules.user.User;
import com.khadamat.api.modules.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final ProfessionalRepository professionalRepository;
    private final UserRepository userRepository;
    private final NotificationService notifications;

    public ReviewService(ReviewRepository reviewRepository, BookingRepository bookingRepository,
                         ProfessionalRepository professionalRepository, UserRepository userRepository,
                         NotificationService notifications) {
        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
        this.professionalRepository = professionalRepository;
        this.userRepository = userRepository;
        this.notifications = notifications;
    }

    @Transactional
    public ReviewResponse create(Long clientId, ReviewRequest req) {
        // 404 si la reservation n'est pas celle de ce client (on ne revele pas son existence).
        Booking booking = bookingRepository.findById(req.bookingId())
                .filter(b -> b.getClientId().equals(clientId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND",
                        "Réservation introuvable."));
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new BusinessException(HttpStatus.CONFLICT, "BOOKING_NOT_COMPLETED",
                    "Vous pouvez noter uniquement une intervention terminée.");
        }
        if (reviewRepository.existsByBookingId(booking.getId())) {
            throw alreadyReviewed();
        }

        String comment = req.comment() == null || req.comment().isBlank() ? null : req.comment().trim();
        Review review;
        try {
            review = reviewRepository.saveAndFlush(new Review(booking.getId(), clientId,
                    booking.getProfessionalId(), req.rating(), comment));
        } catch (DataIntegrityViolationException e) {
            throw alreadyReviewed(); // deux envois simultanes : l'index UNIQUE de MySQL tranche
        }

        // Verrou sur le professionnel puis recalcul de sa moyenne a partir de tous ses avis.
        professionalRepository.findForUpdate(booking.getProfessionalId()).ifPresent(p -> {
            Object[] stats = reviewRepository.statsOf(p.getUserId()).get(0);
            int count = ((Number) stats[0]).intValue();
            BigDecimal avg = BigDecimal.valueOf(((Number) stats[1]).doubleValue()).setScale(2, RoundingMode.HALF_UP);
            p.setRating(avg, count);
            professionalRepository.save(p);
        });
        notifications.notify(booking.getProfessionalId(), "REVIEW_RECEIVED", "Nouvel avis",
                "Vous avez reçu une note de " + req.rating() + "/5.", booking.getId());
        return toResponse(review, authorName(clientId));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> listFor(Long professionalId, int page, int size) {
        Page<Review> result = reviewRepository.findByProfessionalId(professionalId,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50),
                        Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))));
        Map<Long, String> names = new HashMap<>();
        List<Long> authorIds = result.getContent().stream().map(Review::getClientId).distinct().toList();
        userRepository.findAllById(authorIds).forEach(u -> names.put(u.getId(), shortName(u)));
        return PageResponse.from(result, r -> toResponse(r, names.getOrDefault(r.getClientId(), "Client")));
    }

    private ReviewResponse toResponse(Review r, String author) {
        return new ReviewResponse(r.getId(), r.getBookingId(), r.getRating(), r.getComment(), author, r.getCreatedAt());
    }

    private String authorName(Long clientId) {
        return userRepository.findById(clientId).map(ReviewService::shortName).orElse("Client");
    }

    /** "Salma B." : le nom de famille complet n'est pas affiche publiquement. */
    private static String shortName(User u) {
        String last = u.getLastName() == null || u.getLastName().isEmpty() ? "" : " " + u.getLastName().charAt(0) + ".";
        return u.getFirstName() + last;
    }

    private BusinessException alreadyReviewed() {
        return new BusinessException(HttpStatus.CONFLICT, "REVIEW_ALREADY_EXISTS",
                "Vous avez déjà noté cette intervention.");
    }
}
