/*
 * Projet : KHADAMAT
 * Fichier : DevDataSeeder.java
 * Description : Cree des comptes et des donnees de demonstration (profil dev, ou SEED_DEMO=true pour une demo hebergee)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.config;

import com.khadamat.api.modules.availability.Availability;
import com.khadamat.api.modules.availability.AvailabilityRepository;
import com.khadamat.api.modules.catalog.Category;
import com.khadamat.api.modules.catalog.CategoryRepository;
import com.khadamat.api.modules.catalog.ServiceOffer;
import com.khadamat.api.modules.catalog.ServiceRepository;
import com.khadamat.api.modules.professional.Professional;
import com.khadamat.api.modules.professional.ProfessionalRepository;
import com.khadamat.api.modules.professional.VerificationStatus;
import com.khadamat.api.modules.user.Role;
import com.khadamat.api.modules.user.User;
import com.khadamat.api.modules.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Actif avec --spring.profiles.active=dev, ou quand la variable SEED_DEMO vaut true (demonstration hebergee). Idempotent : peut etre relance sans creer de doublons
 * et complete les donnees manquantes d'une base deja initialisee.
 */
@Component
@ConditionalOnProperty(name = "khadamat.seed.demo", havingValue = "true")
public class DevDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final UserRepository userRepository;
    private final ProfessionalRepository professionalRepository;
    private final CategoryRepository categoryRepository;
    private final ServiceRepository serviceRepository;
    private final AvailabilityRepository availabilityRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataSeeder(UserRepository userRepository, ProfessionalRepository professionalRepository,
                         CategoryRepository categoryRepository, ServiceRepository serviceRepository,
                         AvailabilityRepository availabilityRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.professionalRepository = professionalRepository;
        this.categoryRepository = categoryRepository;
        this.serviceRepository = serviceRepository;
        this.availabilityRepository = availabilityRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        ensureUser(Role.ADMIN, "Karim", "Admin", "admin@khadamat.ma", "0600000001", "Admin#2026");
        ensureUser(Role.CLIENT, "Salma", "Bennani", "client@khadamat.ma", "0600000002", "Client#2026");

        //            prenom     nom          email                  tel           commerce              ville        categorie     service                          min  max  note  avis  faits
        ensurePro("Hassan", "Benali", "pro@khadamat.ma", "0600000003", "Plomberie Benali", "Casablanca",
                "Plomberie", "Réparation de fuite", 150, 300, "4.60", 12, 15);
        ensurePro("Rachid", "El Amrani", "rachid@khadamat.ma", "0600000004", "Électricité Amrani", "Casablanca",
                "Électricité", "Dépannage électrique", 200, 400, "4.30", 8, 10);
        ensurePro("Khadija", "Naciri", "khadija@khadamat.ma", "0600000005", "Ménage Naciri", "Rabat",
                "Ménage", "Ménage complet (3 h)", 120, 200, "4.80", 20, 25);
        ensurePro("Mohamed", "Chraibi", "mohamed@khadamat.ma", "0600000006", "Réparation Chraibi", "Marrakech",
                "Réparation", "Réparation d'électroménager", 100, 250, "4.10", 5, 6);
        ensurePro("Said", "Ouazzani", "said@khadamat.ma", "0600000007", "Plomberie Ouazzani", "Marrakech",
                "Plomberie", "Installation de chauffe-eau", 250, 500, "4.90", 2, 3);
    }

    private User ensureUser(Role role, String first, String last, String email, String phone, String password) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            log.info("[DEV] Compte de démonstration créé : {} / {}", email, password);
            return userRepository.save(new User(role, first, last, email, phone, passwordEncoder.encode(password)));
        });
    }

    private void ensurePro(String first, String last, String email, String phone, String business, String city,
                           String categoryName, String serviceTitle, int priceMin, int priceMax,
                           String rating, int ratingCount, int completed) {
        User user = ensureUser(Role.PROFESSIONAL, first, last, email, phone, "Pro#2026x");

        Professional profile = professionalRepository.findById(user.getId()).orElseGet(() ->
                professionalRepository.save(new Professional(user.getId(), business, city)));
        if (profile.getVerificationStatus() != VerificationStatus.VERIFIED) {
            profile.setVerificationStatus(VerificationStatus.VERIFIED);
            profile.setVerifiedAt(LocalDateTime.now());
            profile.setBio("Professionnel expérimenté, intervention rapide et soignée à " + city + ".");
            profile.setExperienceYears(Math.max(1, completed / 2));
            profile.setStats(new BigDecimal(rating), ratingCount, completed);
            professionalRepository.save(profile);
        }

        if (profile.getLatitude() == null) {
            // Coordonnees de demonstration : centre de la ville + petit decalage propre a chaque professionnel.
            double[] center = switch (city) {
                case "Rabat" -> new double[]{34.0209, -6.8416};
                case "Marrakech" -> new double[]{31.6295, -7.9811};
                default -> new double[]{33.5731, -7.5898};
            };
            double offsetLat = (Math.abs(email.hashCode()) % 100) / 2500.0;
            double offsetLng = (Math.abs((email + "x").hashCode()) % 100) / 2500.0;
            profile.setLatitude(BigDecimal.valueOf(center[0] + offsetLat).setScale(6, java.math.RoundingMode.HALF_UP));
            profile.setLongitude(BigDecimal.valueOf(center[1] + offsetLng).setScale(6, java.math.RoundingMode.HALF_UP));
            professionalRepository.save(profile);
        }

        if (serviceRepository.countByProfessionalId(user.getId()) == 0) {
            Category category = categoryRepository.findByActiveTrueOrderByNameFrAsc().stream()
                    .filter(c -> c.getNameFr().equals(categoryName)).findFirst().orElse(null);
            if (category != null) {
                serviceRepository.save(new ServiceOffer(user.getId(), category.getId(), serviceTitle,
                        "Prix selon la complexité, devis ferme proposé avant l'intervention.",
                        BigDecimal.valueOf(priceMin), BigDecimal.valueOf(priceMax), 60));
            }
        }

        if (availabilityRepository.countByProfessionalId(user.getId()) == 0) {
            for (int day = 1; day <= 6; day++) { // lundi a samedi, 09:00-18:00
                availabilityRepository.save(new Availability(user.getId(), day, LocalTime.of(9, 0), LocalTime.of(18, 0)));
            }
        }
    }
}
