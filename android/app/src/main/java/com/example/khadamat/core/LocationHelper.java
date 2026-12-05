/*
 * Projet : KHADAMAT
 * Fichier : LocationHelper.java
 * Description : Position de l'appareil via LocationManager (API Android), sans bibliotheque externe
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.core;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;

import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;

import java.util.ArrayList;
import java.util.List;

/**
 * La permission n'est demandee que lorsque l'utilisateur touche "Autour de moi". Sans permission,
 * l'application continue de fonctionner : le classement se fait alors par note, sans distance.
 */
public final class LocationHelper {

    private static final long FRESH_MS = 2 * 60 * 1000;

    public static final String[] PERMISSIONS = {
            Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION};

    public interface Callback {
        void onLocation(double lat, double lng);

        void onUnavailable();
    }

    private LocationHelper() {
    }

    public static boolean hasPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission") // la permission est verifiee juste au-dessus
    public static void requestOnce(Context context, Callback callback) {
        LocationManager manager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (manager == null || !hasPermission(context)) {
            callback.onUnavailable();
            return;
        }
        // 1. derniere position connue (instantane)
        Location best = null;
        for (String provider : manager.getProviders(true)) {
            try {
                Location l = manager.getLastKnownLocation(provider);
                if (l != null && (best == null || l.getTime() > best.getTime())) {
                    best = l;
                }
            } catch (SecurityException ignored) {
                // permission retiree entre-temps
            }
        }
        // Une position recente (moins de 2 minutes) est utilisee tout de suite. Une position plus ancienne est
        // seulement un dernier recours : sur l'emulateur elle peut dater d'avant le reglage de la position.
        if (best != null && System.currentTimeMillis() - best.getTime() < FRESH_MS) {
            callback.onLocation(best.getLatitude(), best.getLongitude());
            return;
        }
        List<String> providers = new ArrayList<>();
        for (String p : new String[]{LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER}) {
            if (manager.isProviderEnabled(p)) {
                providers.add(p);
            }
        }
        fetchFresh(manager, context, providers, 0, best, callback);
    }

    /** Essaie chaque source l'une apres l'autre ; si aucune ne repond, utilise la derniere position connue. */
    @SuppressLint("MissingPermission")
    private static void fetchFresh(LocationManager manager, Context context, List<String> providers, int index,
                                   Location stale, Callback callback) {
        if (index >= providers.size()) {
            if (stale != null) {
                callback.onLocation(stale.getLatitude(), stale.getLongitude());
            } else {
                callback.onUnavailable();
            }
            return;
        }
        LocationManagerCompat.getCurrentLocation(manager, providers.get(index), null,
                ContextCompat.getMainExecutor(context), location -> {
                    if (location != null) {
                        callback.onLocation(location.getLatitude(), location.getLongitude());
                    } else {
                        fetchFresh(manager, context, providers, index + 1, stale, callback);
                    }
                });
    }
}
