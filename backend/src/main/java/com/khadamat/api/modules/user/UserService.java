/*
 * Projet : KHADAMAT
 * Fichier : UserService.java
 * Description : Regles metier du profil utilisateur
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.user;

import com.khadamat.api.common.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public UserResponse getMe(Long userId) {
        return UserResponse.from(find(userId));
    }

    @Transactional
    public UserResponse updateMe(Long userId, UpdateProfileRequest req) {
        User user = find(userId);
        String phone = PhoneUtil.normalize(req.phone());
        if (userRepository.existsByPhoneAndIdNot(phone, userId)) {
            throw new BusinessException(HttpStatus.CONFLICT, "PHONE_ALREADY_USED",
                    "Ce numéro de téléphone est déjà utilisé.");
        }
        user.setFirstName(req.firstName().trim());
        user.setLastName(req.lastName().trim());
        user.setPhone(phone);
        if (req.preferredLanguage() != null) {
            user.setPreferredLanguage(req.preferredLanguage());
        }
        return UserResponse.from(userRepository.save(user));
    }

    private User find(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND",
                        "Utilisateur introuvable."));
    }
}
