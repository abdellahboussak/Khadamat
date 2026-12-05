/*
 * Projet : KHADAMAT
 * Fichier : SecurityConfig.java
 * Description : Configuration Spring Security : API sans session, JWT, routes publiques et reponses 401/403 en JSON
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.khadamat.api.common.ApiError;
import com.khadamat.api.modules.user.UserRepository;
import com.khadamat.api.security.JwtAuthFilter;
import com.khadamat.api.security.JwtService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public SecurityFilterChain apiSecurity(HttpSecurity http, JwtService jwtService,
                                           UserRepository userRepository,
                                           ObjectMapper mapper) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // API sans session ni cookie : pas de CSRF
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/categories").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> writeError(mapper, res, 401,
                                "UNAUTHORIZED", "Authentification requise.", req.getRequestURI()))
                        .accessDeniedHandler((req, res, ex) -> writeError(mapper, res, 403,
                                "FORBIDDEN", "Accès refusé.", req.getRequestURI())))
                .addFilterBefore(new JwtAuthFilter(jwtService, userRepository),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private void writeError(ObjectMapper mapper, HttpServletResponse res, int status,
                            String code, String message, String path) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        mapper.writeValue(res.getOutputStream(), ApiError.of(status, code, message, path));
    }
}
