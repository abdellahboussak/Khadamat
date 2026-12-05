/*
 * Projet : KHADAMAT
 * Fichier : VerificationService.java
 * Description : Demande de verification d'un professionnel (CIN, photo de la carte et selfie chiffres) et decision de l'administrateur
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.professional;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.modules.notification.NotificationService;
import com.khadamat.api.modules.professional.VerificationDtos.PendingVerificationResponse;
import com.khadamat.api.modules.user.Role;
import com.khadamat.api.modules.user.User;
import com.khadamat.api.modules.user.UserRepository;
import com.khadamat.api.security.CinCrypto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class VerificationService {

    /** 1 ou 2 lettres suivies de 5 a 8 chiffres (ex. AB123456). */
    static final String CIN_REGEX = "^[A-Za-z]{1,2}[0-9]{5,8}$";

    private final ProfessionalRepository professionalRepository;
    private final UserRepository userRepository;
    private final CinCrypto cinCrypto;
    private final NotificationService notifications;
    private final VerificationDocumentRepository documents;

    public VerificationService(ProfessionalRepository professionalRepository, UserRepository userRepository,
                               CinCrypto cinCrypto, NotificationService notifications,
                               VerificationDocumentRepository documents) {
        this.documents = documents;
        this.professionalRepository = professionalRepository;
        this.userRepository = userRepository;
        this.cinCrypto = cinCrypto;
        this.notifications = notifications;
    }

    /** Nom tel qu'ecrit sur la carte : lettres, espaces, apostrophe, tiret, point (3 a 120 caracteres). */
    static final String CARD_NAME_REGEX = "^\\p{L}[\\p{L} '.\\-]{2,119}$";

    /** Taille maximale d'une photo apres compression par l'application (3 Mo). */
    static final int MAX_IMAGE_BYTES = 3 * 1024 * 1024;

    /** Une photo valide est un vrai JPEG ou PNG : on lit les premiers octets, pas l'extension du fichier. */
    static boolean isImage(byte[] data) {
        if (data == null || data.length < 12 || data.length > MAX_IMAGE_BYTES) {
            return false;
        }
        boolean jpeg = (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF;
        boolean png = (data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G';
        return jpeg || png;
    }

    @Transactional
    public void submit(Long professionalId, String cin, String cardName, byte[] cardImage, byte[] selfieImage) {
        String clean = cin == null ? "" : cin.trim().toUpperCase();
        if (!clean.matches(CIN_REGEX)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_CIN",
                    "Numéro de CIN invalide (ex. AB123456).");
        }
        String name = cardName == null ? "" : cardName.trim().replaceAll("\\s+", " ");
        if (!name.matches(CARD_NAME_REGEX)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_CARD_NAME",
                    "Le nom de la carte est invalide (lettres uniquement, 3 caractères minimum).");
        }
        if (!isImage(cardImage) || !isImage(selfieImage)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE",
                    "Photo invalide : envoyez une image JPEG ou PNG de 3 Mo maximum.");
        }
        Professional p = find(professionalId);
        if (p.getVerificationStatus() == VerificationStatus.PENDING
                || p.getVerificationStatus() == VerificationStatus.VERIFIED) {
            throw new BusinessException(HttpStatus.CONFLICT, "VERIFICATION_NOT_ALLOWED",
                    "Votre profil est déjà en cours de vérification ou vérifié.");
        }
        p.setCinEncrypted(cinCrypto.encrypt(clean));
        p.setVerificationStatus(VerificationStatus.PENDING);
        p.setVerificationNote(null);
        professionalRepository.save(p);
        documents.save(new VerificationDocument(professionalId, name, cinCrypto.encryptBytes(cardImage),
                cinCrypto.encryptBytes(selfieImage)));

        for (User admin : userRepository.findByRole(Role.ADMIN)) {
            notifications.notify(admin.getId(), "VERIFICATION_REQUESTED", "Demande de vérification",
                    p.getBusinessName() + " (" + p.getCity() + ") demande la vérification de son profil.", null);
        }
    }

    @Transactional(readOnly = true)
    public List<PendingVerificationResponse> listPending() {
        return professionalRepository.findByVerificationStatusOrderByUserIdAsc(VerificationStatus.PENDING).stream()
                .map(p -> {
                    User u = userRepository.findById(p.getUserId()).orElse(null);
                    return new PendingVerificationResponse(p.getUserId(),
                            u == null ? "" : u.getFirstName(), u == null ? "" : u.getLastName(),
                            p.getBusinessName(), p.getCity(), u == null ? "" : u.getPhone(),
                            u == null ? "" : u.getEmail(),
                            p.getCinEncrypted() == null ? "" : cinCrypto.decrypt(p.getCinEncrypted()));
                })
                .toList();
    }

    @Transactional
    public void approve(Long professionalId) {
        Professional p = requirePending(professionalId);
        p.setVerificationStatus(VerificationStatus.VERIFIED);
        p.setVerifiedAt(LocalDateTime.now());
        p.setVerificationNote(null);
        professionalRepository.save(p);
        documents.deleteById(professionalId); // les photos ne sont gardees que pendant l'examen
        notifications.notify(professionalId, "VERIFICATION_APPROVED", "Profil vérifié",
                "Félicitations ! Votre profil est vérifié et visible par les clients.", null);
    }

    @Transactional
    public void reject(Long professionalId, String note) {
        Professional p = requirePending(professionalId);
        p.setVerificationStatus(VerificationStatus.REJECTED);
        p.setVerificationNote(note.trim());
        professionalRepository.save(p);
        documents.deleteById(professionalId);
        notifications.notify(professionalId, "VERIFICATION_REJECTED", "Vérification refusée",
                "Votre demande a été refusée : " + note.trim() + ". Vous pouvez la soumettre à nouveau.", null);
    }

    private Professional requirePending(Long professionalId) {
        Professional p = find(professionalId);
        if (p.getVerificationStatus() != VerificationStatus.PENDING) {
            throw new BusinessException(HttpStatus.CONFLICT, "VERIFICATION_NOT_PENDING",
                    "Ce professionnel n'a pas de demande en attente.");
        }
        return p;
    }

    private Professional find(Long professionalId) {
        return professionalRepository.findById(professionalId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PROFESSIONAL_NOT_FOUND",
                        "Professionnel introuvable."));
    }
}
