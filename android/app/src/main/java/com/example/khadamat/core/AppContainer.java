/*
 * Projet : KHADAMAT
 * Fichier : AppContainer.java
 * Description : Conteneur de dependances : cree Retrofit, la session et les repositories une seule fois
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat.core;

import android.content.Context;

import com.example.khadamat.data.remote.AuthApi;
import com.example.khadamat.data.remote.BookingApi;
import com.example.khadamat.data.remote.NotificationApi;
import com.example.khadamat.data.remote.CatalogApi;
import com.example.khadamat.data.remote.ProviderApi;
import com.example.khadamat.data.remote.TokenAuthenticator;
import com.example.khadamat.data.repository.AuthRepository;
import com.example.khadamat.data.repository.BookingRepository;
import com.example.khadamat.data.repository.NotificationRepository;
import com.example.khadamat.data.repository.CatalogRepository;
import com.example.khadamat.data.repository.ProviderRepository;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class AppContainer {

    private static AppContainer instance;

    public final SessionManager session;
    public final AuthRepository auth;
    public final CatalogRepository catalog;
    public final ProviderRepository provider;
    public final BookingRepository bookings;
    public final NotificationRepository notifications;

    public static synchronized void init(Context context) {
        if (instance == null) {
            instance = new AppContainer(context.getApplicationContext());
        }
    }

    public static AppContainer get() {
        return instance;
    }

    private AppContainer(Context context) {
        session = new SessionManager(context);

        // Client "simple" : sert uniquement a rafraichir le jeton (pas d'Authenticator, pour eviter une boucle).
        OkHttpClient plainClient = baseClient().build();
        AuthApi refreshApi = buildRetrofit(plainClient).create(AuthApi.class);

        // Niveau BASIC : journalise l'URL et le code HTTP, jamais le contenu (mots de passe, jetons).
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

        OkHttpClient client = baseClient()
                .addInterceptor(chain -> {
                    Request request = chain.request();
                    String token = session.getAccessToken();
                    boolean authRoute = request.url().encodedPath().startsWith("/api/auth/");
                    if (token != null && !authRoute && request.header("Authorization") == null) {
                        request = request.newBuilder().header("Authorization", "Bearer " + token).build();
                    }
                    return chain.proceed(request);
                })
                .authenticator(new TokenAuthenticator(session, refreshApi))
                .addInterceptor(logging)
                .build();

        Retrofit retrofit = buildRetrofit(client);
        auth = new AuthRepository(retrofit.create(AuthApi.class), session);
        catalog = new CatalogRepository(retrofit.create(CatalogApi.class));
        provider = new ProviderRepository(retrofit.create(ProviderApi.class));
        bookings = new BookingRepository(retrofit.create(BookingApi.class));
        notifications = new NotificationRepository(retrofit.create(NotificationApi.class));
    }

    private static OkHttpClient.Builder baseClient() {
        return new OkHttpClient.Builder()
                // Large : l'hebergement gratuit s'endort et met environ 1 minute a se reveiller.
                .connectTimeout(45, TimeUnit.SECONDS)
                .readTimeout(90, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS);
    }

    private static Retrofit buildRetrofit(OkHttpClient client) {
        return new Retrofit.Builder()
                .baseUrl(Constants.BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
    }
}
