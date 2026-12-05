/*
 * Projet : KHADAMAT
 * Fichier : JwtAuthFilter.java
 * Description : Filtre qui lit le jeton Bearer et authentifie l'utilisateur (role relu en base)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.security;

import com.khadamat.api.modules.user.UserRepository;
import com.khadamat.api.modules.user.UserStatus;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Volontairement NON declare comme @Component : il est cree dans SecurityConfig
 * pour n'etre execute qu'une seule fois (dans la chaine de securite).
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Long userId = Long.valueOf(jwtService.parse(header.substring(7)).getSubject());
                // Le role et l'etat du compte sont relus en base : un compte suspendu est refuse
                // immediatement, meme avec un jeton encore valide.
                userRepository.findById(userId)
                        .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                        .ifPresent(u -> {
                            UserPrincipal principal = new UserPrincipal(u.getId(), u.getRole(), u.getEmail());
                            var auth = new UsernamePasswordAuthenticationToken(principal, null,
                                    List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name())));
                            SecurityContextHolder.getContext().setAuthentication(auth);
                        });
            } catch (JwtException | IllegalArgumentException e) {
                // Jeton invalide ou expire : on n'authentifie pas, l'EntryPoint renverra 401.
            }
        }
        chain.doFilter(request, response);
    }
}
