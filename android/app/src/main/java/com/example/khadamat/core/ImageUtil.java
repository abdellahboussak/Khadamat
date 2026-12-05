/*
 * Projet : KHADAMAT
 * Fichier : ImageUtil.java
 * Description : Lecture d'une photo, redressement, reduction (1280 px) et compression JPEG avant l'envoi
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.core;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class ImageUtil {

    /** Plus grand cote de la photo envoyee : assez net pour lire une carte, assez leger pour le reseau. */
    public static final int MAX_SIDE = 1280;
    /** Le serveur refuse au-dela de 3 Mo ; on garde de la marge. */
    private static final int MAX_BYTES = 2_500_000;

    private ImageUtil() {
    }

    /** Plus petit diviseur (puissance de 2) qui garde le grand cote au moins egal a targetSide. */
    public static int sampleSize(int longestSide, int targetSide) {
        int sample = 1;
        while (longestSide / (sample * 2) >= targetSide) {
            sample *= 2;
        }
        return sample;
    }

    /** Photo prete a l'envoi : redressee, 1280 px maximum, JPEG. */
    public static byte[] toJpeg(ContentResolver resolver, Uri uri) throws IOException {
        Bitmap bitmap = decode(resolver, uri, MAX_SIDE);
        try {
            for (int quality = 82; quality >= 40; quality -= 14) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out);
                if (out.size() <= MAX_BYTES || quality <= 40) {
                    return out.toByteArray();
                }
            }
            throw new IOException("compression impossible");
        } finally {
            bitmap.recycle();
        }
    }

    /** Petite image pour l'apercu a l'ecran. */
    public static Bitmap preview(ContentResolver resolver, Uri uri) throws IOException {
        return decode(resolver, uri, 600);
    }

    private static Bitmap decode(ContentResolver resolver, Uri uri, int maxSide) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) {
                throw new IOException("fichier introuvable");
            }
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("ce fichier n'est pas une image");
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize(Math.max(bounds.outWidth, bounds.outHeight), maxSide);
        Bitmap decoded;
        try (InputStream in = resolver.openInputStream(uri)) {
            decoded = BitmapFactory.decodeStream(in, null, options);
        }
        if (decoded == null) {
            throw new IOException("lecture impossible");
        }
        Matrix matrix = new Matrix();
        matrix.postRotate(readRotation(resolver, uri));
        float scale = Math.min(1f, (float) maxSide / Math.max(decoded.getWidth(), decoded.getHeight()));
        matrix.postScale(scale, scale);
        Bitmap result = Bitmap.createBitmap(decoded, 0, 0, decoded.getWidth(), decoded.getHeight(), matrix, true);
        if (result != decoded) {
            decoded.recycle();
        }
        return result;
    }

    private static int readRotation(ContentResolver resolver, Uri uri) {
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) {
                return 0;
            }
            int orientation = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL);
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return 270;
                default:
                    return 0;
            }
        } catch (IOException e) {
            return 0;
        }
    }
}
