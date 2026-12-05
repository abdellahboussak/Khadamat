/*
 * Projet : KHADAMAT
 * Fichier : VerificationServiceTest.java
 * Description : Tests unitaires de la verification des professionnels (CIN, photos, decision admin)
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VerificationServiceTest {

    private static final Long PRO = 20L;
    private static final String NAME = "Hassan Benali";
    /** Debut d'un vrai fichier JPEG (FF D8 FF E0 ... JFIF). */
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F', 0, 1, 2};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 13, 73};

    @Mock private ProfessionalRepository professionalRepository;
    @Mock private UserRepository userRepository;
    @Mock private NotificationService notifications;
    @Mock private VerificationDocumentRepository documents;

    private final CinCrypto crypto = new CinCrypto("unit-test-cin-key-123456");
    private VerificationService service;
    private Professional professional;

    @BeforeEach
    void setUp() {
        service = new VerificationService(professionalRepository, userRepository, crypto, notifications, documents);
        professional = new Professional(PRO, "Plomberie Benali", "Casablanca");
        when(professionalRepository.findById(PRO)).thenReturn(Optional.of(professional));
        User admin = new User(Role.ADMIN, "Karim", "Admin", "admin@khadamat.ma", "0600000001", "hash");
        ReflectionTestUtils.setField(admin, "id", 1L);
        when(userRepository.findByRole(Role.ADMIN)).thenReturn(List.of(admin));
    }

    @Test
    void invalidCinFormatIsRejected() {
        for (String bad : new String[]{"", "12345678", "ABC12345", "AB12", "AB 123456!"}) {
            BusinessException ex = assertThrows(BusinessException.class, () -> service.submit(PRO, bad, NAME, JPEG, JPEG));
            assertEquals("INVALID_CIN", ex.getCode());
        }
        verify(professionalRepository, never()).save(any());
    }

    @Test
    void validCinIsEncryptedStatusBecomesPendingAndAdminsAreNotified() {
        service.submit(PRO, " ab123456 ", NAME, JPEG, PNG);

        assertEquals(VerificationStatus.PENDING, professional.getVerificationStatus());
        assertNotNull(professional.getCinEncrypted());
        assertFalse(professional.getCinEncrypted().contains("AB123456"));
        assertEquals("AB123456", crypto.decrypt(professional.getCinEncrypted()));
        verify(notifications).notify(eq(1L), eq("VERIFICATION_REQUESTED"), any(), any(), isNull());
    }

    @Test
    void photosAreEncryptedBeforeBeingStored() {
        service.submit(PRO, "AB123456", " Hassan   Benali ", JPEG, PNG);

        org.mockito.ArgumentCaptor<VerificationDocument> captor =
                org.mockito.ArgumentCaptor.forClass(VerificationDocument.class);
        verify(documents).save(captor.capture());
        VerificationDocument doc = captor.getValue();
        assertEquals("Hassan Benali", doc.getCardName());
        assertFalse(java.util.Arrays.equals(JPEG, doc.getCardImage()));
        assertTrue(java.util.Arrays.equals(JPEG, crypto.decryptBytes(doc.getCardImage())));
        assertTrue(java.util.Arrays.equals(PNG, crypto.decryptBytes(doc.getSelfieImage())));
    }

    @Test
    void invalidCardNameIsRejected() {
        for (String bad : new String[]{null, "", "  ", "Ab", "Hassan123", "<script>"}) {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> service.submit(PRO, "AB123456", bad, JPEG, JPEG));
            assertEquals("INVALID_CARD_NAME", ex.getCode());
        }
        verify(documents, never()).save(any());
    }

    @Test
    void onlyRealJpegOrPngPhotosAreAccepted() {
        byte[] text = "ceci n'est pas une image".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] tooBig = new byte[VerificationService.MAX_IMAGE_BYTES + 1];
        System.arraycopy(JPEG, 0, tooBig, 0, JPEG.length);
        for (byte[][] pair : new byte[][][]{{text, JPEG}, {JPEG, text}, {null, JPEG}, {JPEG, new byte[0]}, {tooBig, JPEG}}) {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> service.submit(PRO, "AB123456", NAME, pair[0], pair[1]));
            assertEquals("INVALID_IMAGE", ex.getCode());
        }
        verify(professionalRepository, never()).save(any());
    }

    @Test
    void cannotSubmitWhilePendingOrAlreadyVerified() {
        professional.setVerificationStatus(VerificationStatus.PENDING);
        assertEquals("VERIFICATION_NOT_ALLOWED",
                assertThrows(BusinessException.class, () -> service.submit(PRO, "AB123456", NAME, JPEG, JPEG)).getCode());
        professional.setVerificationStatus(VerificationStatus.VERIFIED);
        assertEquals("VERIFICATION_NOT_ALLOWED",
                assertThrows(BusinessException.class, () -> service.submit(PRO, "AB123456", NAME, JPEG, JPEG)).getCode());
    }

    @Test
    void rejectedProfessionalCanSubmitAgain() {
        professional.setVerificationStatus(VerificationStatus.REJECTED);
        professional.setVerificationNote("CIN illisible");
        service.submit(PRO, "AB123456", NAME, JPEG, JPEG);
        assertEquals(VerificationStatus.PENDING, professional.getVerificationStatus());
        assertNull(professional.getVerificationNote());
    }

    @Test
    void approveMakesTheProfileVerifiedAndNotifiesTheProfessional() {
        professional.setVerificationStatus(VerificationStatus.PENDING);
        service.approve(PRO);
        assertEquals(VerificationStatus.VERIFIED, professional.getVerificationStatus());
        verify(notifications).notify(eq(PRO), eq("VERIFICATION_APPROVED"), any(), any(), isNull());
        verify(documents).deleteById(PRO);
    }

    @Test
    void rejectStoresTheReasonAndOnlyWorksOnPendingRequests() {
        assertEquals("VERIFICATION_NOT_PENDING",
                assertThrows(BusinessException.class, () -> service.reject(PRO, "x")).getCode());

        professional.setVerificationStatus(VerificationStatus.PENDING);
        service.reject(PRO, "  CIN illisible ");
        assertEquals(VerificationStatus.REJECTED, professional.getVerificationStatus());
        assertEquals("CIN illisible", professional.getVerificationNote());
        verify(documents).deleteById(PRO);
    }

    @Test
    void adminListShowsTheDecryptedCin() {
        professional.setVerificationStatus(VerificationStatus.PENDING);
        professional.setCinEncrypted(crypto.encrypt("AB123456"));
        User u = new User(Role.PROFESSIONAL, "Hassan", "Benali", "pro@khadamat.ma", "0600000003", "hash");
        when(userRepository.findById(PRO)).thenReturn(Optional.of(u));
        when(professionalRepository.findByVerificationStatusOrderByUserIdAsc(VerificationStatus.PENDING))
                .thenReturn(List.of(professional));

        List<PendingVerificationResponse> pending = service.listPending();

        assertEquals(1, pending.size());
        assertEquals("AB123456", pending.get(0).cin());
        assertEquals("Hassan", pending.get(0).firstName());
    }
}
