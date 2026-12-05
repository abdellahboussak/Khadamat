/*
 * Projet : KHADAMAT
 * Fichier : BookingService.java
 * Description : Regles metier des reservations : creation, acceptation, annulation, PIN, fin, expiration
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.booking;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.common.PageResponse;
import com.khadamat.api.modules.availability.SlotService;
import com.khadamat.api.modules.booking.BookingDtos.AcceptRequest;
import com.khadamat.api.modules.booking.BookingDtos.BookingCreateRequest;
import com.khadamat.api.modules.booking.BookingDtos.BookingResponse;
import com.khadamat.api.modules.catalog.ServiceOffer;
import com.khadamat.api.modules.matching.PriceBenchmarkService;
import com.khadamat.api.modules.catalog.ServiceRepository;
import com.khadamat.api.modules.notification.NotificationService;
import com.khadamat.api.modules.professional.Professional;
import com.khadamat.api.modules.professional.ProfessionalRepository;
import com.khadamat.api.modules.professional.ProfessionalService;
import com.khadamat.api.modules.review.ReviewRepository;
import com.khadamat.api.modules.user.Address;
import com.khadamat.api.modules.user.AddressRepository;
import com.khadamat.api.modules.user.User;
import com.khadamat.api.modules.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class BookingService {

    static final int MAX_PIN_ATTEMPTS = 5;
    static final int PENDING_EXPIRY_HOURS = 24;
    private static final Set<BookingStatus> BLOCKING = EnumSet.of(BookingStatus.ACCEPTED, BookingStatus.IN_PROGRESS);
    private static final Set<BookingStatus> CONTACT_VISIBLE =
            EnumSet.of(BookingStatus.ACCEPTED, BookingStatus.IN_PROGRESS, BookingStatus.COMPLETED);
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final BookingRepository bookingRepository;
    private final BookingStatusHistoryRepository historyRepository;
    private final AddressRepository addressRepository;
    private final ServiceRepository serviceRepository;
    private final ProfessionalRepository professionalRepository;
    private final ProfessionalService professionalService;
    private final SlotService slotService;
    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final PriceBenchmarkService priceBenchmark;
    private final NotificationService notifications;
    private final Clock clock;

    public BookingService(BookingRepository bookingRepository, BookingStatusHistoryRepository historyRepository,
                          AddressRepository addressRepository, ServiceRepository serviceRepository,
                          ProfessionalRepository professionalRepository, ProfessionalService professionalService,
                          SlotService slotService, UserRepository userRepository, ReviewRepository reviewRepository,
                          PriceBenchmarkService priceBenchmark, NotificationService notifications, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.historyRepository = historyRepository;
        this.addressRepository = addressRepository;
        this.serviceRepository = serviceRepository;
        this.professionalRepository = professionalRepository;
        this.professionalService = professionalService;
        this.slotService = slotService;
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.priceBenchmark = priceBenchmark;
        this.notifications = notifications;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ creation

    @Transactional
    public BookingResponse create(Long clientId, BookingCreateRequest req) {
        professionalService.requirePublic(req.professionalId());
        ServiceOffer service = serviceRepository.findById(req.serviceId())
                .filter(s -> s.getProfessionalId().equals(req.professionalId()) && s.isActive())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND",
                        "Service introuvable."));

        // Le creneau demande doit etre dans la liste calculee par le serveur (disponibilite, preavis, pas deja pris).
        String hhmm = String.format("%02d:%02d", req.time().getHour(), req.time().getMinute());
        if (!slotService.freeSlots(req.professionalId(), req.date(), service.getId()).contains(hhmm)) {
            throw new BusinessException(HttpStatus.CONFLICT, "SLOT_UNAVAILABLE", "Ce créneau n'est plus disponible.");
        }
        LocalDateTime start = LocalDateTime.of(req.date(), req.time().withSecond(0).withNano(0));
        if (bookingRepository.existsByClientIdAndProfessionalIdAndScheduledStartAndStatus(
                clientId, req.professionalId(), start, BookingStatus.PENDING)) {
            throw new BusinessException(HttpStatus.CONFLICT, "BOOKING_ALREADY_EXISTS",
                    "Vous avez déjà une demande en attente pour ce créneau.");
        }

        Address address = addressRepository.save(new Address(clientId, req.address().line1().trim(),
                blankToNull(req.address().district()), req.address().city().trim()));
        Booking booking = bookingRepository.save(new Booking(clientId, req.professionalId(), service.getId(),
                address.getId(), start, service.getDurationMinutes(), blankToNull(req.description()),
                service.getPriceMin()));
        log(booking, null, BookingStatus.PENDING, clientId, null);

        notifications.notify(req.professionalId(), "BOOKING_CREATED", "Nouvelle demande",
                fullName(clientId) + " demande « " + service.getTitle() + " » le " + WHEN.format(start) + ".",
                booking.getId());
        return view(booking, clientId);
    }

    // ------------------------------------------------------------------ consultation

    @Transactional(readOnly = true)
    public PageResponse<BookingResponse> listMine(Long clientId, List<BookingStatus> statuses, int page, int size) {
        Page<Booking> result = bookingRepository.findByClientIdAndStatusIn(clientId, orAll(statuses), pageable(page, size));
        return toPage(result, clientId);
    }

    @Transactional(readOnly = true)
    public PageResponse<BookingResponse> listIncoming(Long professionalId, List<BookingStatus> statuses,
                                                      int page, int size) {
        Page<Booking> result = bookingRepository.findByProfessionalIdAndStatusIn(professionalId, orAll(statuses),
                pageable(page, size));
        return toPage(result, professionalId);
    }

    @Transactional(readOnly = true)
    public BookingResponse get(Long viewerId, Long bookingId) {
        return view(findInvolved(viewerId, bookingId), viewerId);
    }

    // ------------------------------------------------------------------ actions du professionnel

    @Transactional
    public BookingResponse accept(Long professionalId, Long bookingId, AcceptRequest req) {
        Booking booking = findAsProfessional(professionalId, bookingId);
        // On verrouille la ligne du professionnel : deux acceptations simultanees passent l'une apres l'autre.
        professionalRepository.findForUpdate(professionalId);
        BookingStateMachine.require(booking.getStatus(), BookingStatus.ACCEPTED, BookingActor.PROFESSIONAL);

        if (!booking.getScheduledStart().isAfter(LocalDateTime.now(clock))) {
            throw new BusinessException(HttpStatus.CONFLICT, "BOOKING_IN_THE_PAST",
                    "Ce rendez-vous est déjà passé.");
        }
        if (!bookingRepository.findOverlapping(professionalId, BLOCKING, booking.getScheduledStart(),
                booking.getScheduledEnd()).isEmpty()) {
            throw new BusinessException(HttpStatus.CONFLICT, "SLOT_UNAVAILABLE",
                    "Vous avez déjà une intervention sur ce créneau.");
        }

        booking.setFinalPrice(req.finalPrice());
        booking.setStartPin(String.format("%04d", RANDOM.nextInt(10_000)));
        booking.setPinAttempts(0);
        change(booking, BookingStatus.ACCEPTED, BookingActor.PROFESSIONAL, professionalId, null);

        notifications.notify(booking.getClientId(), "BOOKING_ACCEPTED", "Demande acceptée",
                "Votre demande du " + WHEN.format(booking.getScheduledStart()) + " est acceptée au prix de "
                        + req.finalPrice().stripTrailingZeros().toPlainString() + " MAD. Votre code PIN est disponible.",
                booking.getId());
        return view(booking, professionalId);
    }

    @Transactional
    public BookingResponse reject(Long professionalId, Long bookingId, String reason) {
        Booking booking = findAsProfessional(professionalId, bookingId);
        booking.setCancelReason(blankToNull(reason));
        change(booking, BookingStatus.REJECTED, BookingActor.PROFESSIONAL, professionalId, blankToNull(reason));
        notifications.notify(booking.getClientId(), "BOOKING_REJECTED", "Demande refusée",
                "Votre demande du " + WHEN.format(booking.getScheduledStart())
                        + " a été refusée. Vous pouvez choisir un autre professionnel.", booking.getId());
        return view(booking, professionalId);
    }

    /** noRollbackFor : le compteur d'essais du PIN doit survivre a l'exception "PIN incorrect". */
    @Transactional(noRollbackFor = BusinessException.class)
    public BookingResponse start(Long professionalId, Long bookingId, String pin) {
        Booking booking = findAsProfessional(professionalId, bookingId);
        BookingStateMachine.require(booking.getStatus(), BookingStatus.IN_PROGRESS, BookingActor.PROFESSIONAL);

        if (!booking.getScheduledStart().toLocalDate().equals(LocalDate.now(clock))) {
            throw new BusinessException(HttpStatus.CONFLICT, "NOT_TODAY",
                    "L'intervention ne peut démarrer que le jour du rendez-vous.");
        }
        if (booking.getPinAttempts() >= MAX_PIN_ATTEMPTS) {
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "PIN_LOCKED",
                    "Trop d'essais. Contactez le support.");
        }
        if (!pin.equals(booking.getStartPin())) {
            booking.setPinAttempts(booking.getPinAttempts() + 1);
            bookingRepository.save(booking);
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PIN", "Code PIN incorrect.");
        }
        booking.setStartPin(null);
        change(booking, BookingStatus.IN_PROGRESS, BookingActor.PROFESSIONAL, professionalId, null);
        return view(booking, professionalId);
    }

    @Transactional
    public BookingResponse complete(Long professionalId, Long bookingId) {
        Booking booking = findAsProfessional(professionalId, bookingId);
        change(booking, BookingStatus.COMPLETED, BookingActor.PROFESSIONAL, professionalId, null);

        professionalRepository.findForUpdate(professionalId).ifPresent(p -> {
            p.recordCompleted();
            professionalRepository.save(p);
        });
        notifications.notify(booking.getClientId(), "BOOKING_COMPLETED", "Intervention terminée",
                "Merci d'avoir utilisé Khadamat ! Vous pouvez maintenant noter le professionnel.", booking.getId());
        return view(booking, professionalId);
    }

    // ------------------------------------------------------------------ annulation (client ou professionnel)

    @Transactional
    public BookingResponse cancel(Long userId, Long bookingId, String reason) {
        Booking booking = findInvolved(userId, bookingId);
        BookingActor actor = booking.getClientId().equals(userId) ? BookingActor.CLIENT : BookingActor.PROFESSIONAL;
        BookingStateMachine.require(booking.getStatus(), BookingStatus.CANCELLED, actor);

        String cleanReason = blankToNull(reason);
        if (booking.getStatus() == BookingStatus.ACCEPTED && cleanReason == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "REASON_REQUIRED",
                    "Merci d'indiquer le motif de l'annulation.");
        }
        boolean late = booking.getStatus() == BookingStatus.ACCEPTED
                && booking.getScheduledStart().isBefore(LocalDateTime.now(clock).plusHours(2));
        booking.setCancelReason(cleanReason);
        booking.setCancelledBy(actor);
        change(booking, BookingStatus.CANCELLED, actor, userId, late ? "LATE_CANCELLATION" : null);

        Long other = actor == BookingActor.CLIENT ? booking.getProfessionalId() : booking.getClientId();
        notifications.notify(other, "BOOKING_CANCELLED", "Réservation annulée",
                "La réservation du " + WHEN.format(booking.getScheduledStart()) + " a été annulée"
                        + (cleanReason == null ? "." : " : " + cleanReason), booking.getId());
        return view(booking, userId);
    }

    // ------------------------------------------------------------------ expiration automatique

    /** Annule les demandes sans reponse depuis 24 h ou dont la date est passee. Appelee par BookingExpiryJob. */
    @Transactional
    public int expireStale() {
        LocalDateTime now = LocalDateTime.now(clock);
        Map<Long, Booking> stale = new LinkedHashMap<>();
        bookingRepository.findByStatusAndCreatedAtBefore(BookingStatus.PENDING, now.minusHours(PENDING_EXPIRY_HOURS))
                .forEach(b -> stale.put(b.getId(), b));
        bookingRepository.findByStatusAndScheduledStartBefore(BookingStatus.PENDING, now)
                .forEach(b -> stale.put(b.getId(), b));
        for (Booking booking : stale.values()) {
            booking.setCancelledBy(BookingActor.SYSTEM);
            booking.setCancelReason("EXPIRED");
            change(booking, BookingStatus.CANCELLED, BookingActor.SYSTEM, null, "EXPIRED");
            notifications.notify(booking.getClientId(), "BOOKING_EXPIRED", "Demande expirée",
                    "Le professionnel n'a pas répondu à votre demande du " + WHEN.format(booking.getScheduledStart())
                            + ". Essayez un autre professionnel.", booking.getId());
        }
        return stale.size();
    }

    // ------------------------------------------------------------------ utilitaires

    /** Applique la transition validee par la machine a etats, la sauvegarde et la trace. */
    private void change(Booking booking, BookingStatus to, BookingActor actor, Long changedBy, String note) {
        BookingStatus from = booking.getStatus();
        BookingStateMachine.require(from, to, actor);
        booking.setStatus(to);
        bookingRepository.save(booking);
        log(booking, from, to, changedBy, note);
    }

    private void log(Booking booking, BookingStatus from, BookingStatus to, Long changedBy, String note) {
        historyRepository.save(new BookingStatusHistory(booking.getId(), from == null ? null : from.name(),
                to.name(), changedBy, note));
    }

    /** 404 (et non 403) si la reservation n'est pas la votre : on ne revele pas son existence. */
    private Booking findInvolved(Long userId, Long bookingId) {
        return bookingRepository.findById(bookingId)
                .filter(b -> b.getClientId().equals(userId) || b.getProfessionalId().equals(userId))
                .orElseThrow(this::notFound);
    }

    private Booking findAsProfessional(Long professionalId, Long bookingId) {
        return bookingRepository.findById(bookingId)
                .filter(b -> b.getProfessionalId().equals(professionalId))
                .orElseThrow(this::notFound);
    }

    private BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Réservation introuvable.");
    }

    private static PageRequest pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50),
                Sort.by(Sort.Order.desc("scheduledStart"), Sort.Order.desc("id")));
    }

    private static Collection<BookingStatus> orAll(List<BookingStatus> statuses) {
        return statuses == null || statuses.isEmpty() ? EnumSet.allOf(BookingStatus.class) : EnumSet.copyOf(statuses);
    }

    private PageResponse<BookingResponse> toPage(Page<Booking> page, Long viewerId) {
        return new PageResponse<>(toResponses(page.getContent(), viewerId), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    private BookingResponse view(Booking booking, Long viewerId) {
        return toResponses(List.of(booking), viewerId).get(0);
    }

    private String fullName(Long userId) {
        return userRepository.findById(userId).map(u -> u.getFirstName() + " " + u.getLastName()).orElse("Un client");
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    /** Construit les reponses d'une liste avec un nombre fixe de requetes (pas une par ligne). */
    private List<BookingResponse> toResponses(List<Booking> bookings, Long viewerId) {
        if (bookings.isEmpty()) {
            return List.of();
        }
        Set<Long> userIds = new HashSet<>();
        Set<Long> serviceIds = new HashSet<>();
        Set<Long> addressIds = new HashSet<>();
        List<Long> bookingIds = new ArrayList<>();
        for (Booking b : bookings) {
            userIds.add(b.getClientId());
            userIds.add(b.getProfessionalId());
            serviceIds.add(b.getServiceId());
            addressIds.add(b.getAddressId());
            bookingIds.add(b.getId());
        }
        Map<Long, User> users = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        Map<Long, Professional> professionals = professionalRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(Professional::getUserId, p -> p));
        Map<Long, ServiceOffer> services = serviceRepository.findAllById(serviceIds).stream()
                .collect(Collectors.toMap(ServiceOffer::getId, s -> s));
        Map<Long, Address> addresses = addressRepository.findAllById(addressIds).stream()
                .collect(Collectors.toMap(Address::getId, a -> a));
        Set<Long> reviewed = new HashSet<>(reviewRepository.findReviewedBookingIds(bookingIds));

        Map<Integer, java.math.BigDecimal> medians = new HashMap<>();
        List<BookingResponse> result = new ArrayList<>();
        for (Booking b : bookings) {
            boolean viewerIsClient = b.getClientId().equals(viewerId);
            boolean contactVisible = CONTACT_VISIBLE.contains(b.getStatus());
            User counterpart = users.get(viewerIsClient ? b.getProfessionalId() : b.getClientId());
            Professional proProfile = professionals.get(b.getProfessionalId());
            String counterpartName = viewerIsClient
                    ? (proProfile != null ? proProfile.getBusinessName() : "")
                    : (counterpart != null ? counterpart.getFirstName() + " " + counterpart.getLastName() : "");
            String phone = contactVisible && counterpart != null ? counterpart.getPhone() : null;

            Address address = addresses.get(b.getAddressId());
            String addressText = "";
            if (address != null) {
                String area = (address.getDistrict() == null ? "" : address.getDistrict() + ", ") + address.getCity();
                // Le professionnel ne voit la rue qu'une fois la demande acceptee.
                addressText = viewerIsClient || contactVisible ? address.getLine1() + ", " + area : area;
            }
            ServiceOffer service = services.get(b.getServiceId());
            // "Prix juste" : visible uniquement par le client, compare le prix a la mediane de la categorie.
            String verdict = null;
            if (viewerIsClient && service != null) {
                java.math.BigDecimal median = medians.computeIfAbsent(service.getCategoryId(), priceBenchmark::medianFor);
                verdict = PriceBenchmarkService.verdict(b.getFinalPrice() != null ? b.getFinalPrice() : b.getEstimatedPrice(), median);
            }
            result.add(new BookingResponse(b.getId(), b.getStatus(), b.getServiceId(),
                    service != null ? service.getTitle() : "", b.getProfessionalId(), b.getClientId(),
                    counterpartName, phone, b.getScheduledStart(), b.getScheduledEnd(), b.getDurationMinutes(),
                    addressText, b.getDescription(), b.getEstimatedPrice(), b.getFinalPrice(),
                    viewerIsClient && b.getStatus() == BookingStatus.ACCEPTED ? b.getStartPin() : null,
                    b.getCancelReason(), b.getCancelledBy(), b.getCreatedAt(),
                    viewerIsClient && b.getStatus() == BookingStatus.COMPLETED && !reviewed.contains(b.getId()), verdict));
        }
        return result;
    }
}
