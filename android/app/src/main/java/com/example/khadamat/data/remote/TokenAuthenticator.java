/*
 * Projet : KHADAMAT
 * Fichier : TokenAuthenticator.java
 * Description : Rafraichit automatiquement le jeton d'acces quand le serveur repond 401
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat.data.remote;

import com.example.khadamat.core.SessionManager;
import com.example.khadamat.data.remote.dto.RefreshRequest;
import com.example.khadamat.data.remote.dto.TokenDto;

import java.io.IOException;

import okhttp3.Authenticator;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;

public class TokenAuthenticator implements Authenticator {

    private static final String RETRY_HEADER = "X-Retry-After-Refresh";

    private final SessionManager session;
    private final AuthApi refreshApi;

    /** refreshApi doit utiliser un client OkHttp SANS cet Authenticator (sinon boucle infinie). */
    public TokenAuthenticator(SessionManager session, AuthApi refreshApi) {
        this.session = session;
        this.refreshApi = refreshApi;
    }

    @Override
    public Request authenticate(Route route, Response response) throws IOException {
        // Un 401 sur login/refresh est une vraie erreur d'identifiants, pas un jeton expire.
        if (response.request().url().encodedPath().startsWith("/api/auth/")) {
            return null;
        }
        if (response.request().header(RETRY_HEADER) != null) {
            return null; // deja reessaye une fois
        }
        String refreshToken = session.getRefreshToken();
        if (refreshToken == null) {
            return null;
        }
        synchronized (this) {
            // Une autre requete a peut-etre deja rafraichi le jeton pendant qu'on attendait.
            String current = session.getAccessToken();
            String sent = response.request().header("Authorization");
            if (current != null && sent != null && !sent.equals("Bearer " + current)) {
                return retryWith(response, current);
            }
            retrofit2.Response<TokenDto> refreshed = refreshApi.refresh(new RefreshRequest(refreshToken)).execute();
            if (refreshed.isSuccessful() && refreshed.body() != null) {
                session.saveTokens(refreshed.body());
                return retryWith(response, refreshed.body().accessToken);
            }
            session.clear(); // refresh refuse : l'utilisateur devra se reconnecter
            return null;
        }
    }

    private Request retryWith(Response response, String accessToken) {
        return response.request().newBuilder()
                .header("Authorization", "Bearer " + accessToken)
                .header(RETRY_HEADER, "1")
                .build();
    }
}
