/*
 * Projet : KHADAMAT
 * Fichier : DiagnosticAssistant.java
 * Description : Assistant de diagnostic par mots-cles (francais, anglais, arabe, darija) : categorie, urgence et date suggerees
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.assistant;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Sans intelligence artificielle externe : gratuit, instantane, testable. Il ne reserve jamais :
 * il propose une categorie et une date, que l'utilisateur doit valider.
 *
 * Fonctionnement : le texte est nettoye (minuscules, sans accents ni ponctuation), puis chaque mot-cle est cherche
 * en debut de mot ("fuit" trouve "fuite"). Un mot-cle qui finit par '$' doit etre un mot entier ("tap$" ne trouve
 * pas "tapis"). Une faute de frappe d'une lettre est tolerée ("robinnet"). Les expressions generiques
 * ("ne marche plus", "en panne") comptent moitie moins qu'un mot precis.
 */
public final class DiagnosticAssistant {

    public record Result(String categoryName, int matches, boolean urgent, LocalDate date) {
    }

    private static final double GENERIC_WEIGHT = 0.5;

    private static final Map<String, List<String>> KEYWORDS = new LinkedHashMap<>();
    private static final Map<String, List<String>> GENERIC = new LinkedHashMap<>();

    static {
        KEYWORDS.put("Plomberie", normalizeAll(List.of(
                // francais
                "plomb", "fuite", "fuit", "robinet", "mitigeur", "tuyau", "canalisation", "evier", "lavabo", "douche",
                "baignoire", "wc", "toilette", "chasse", "chauffe-eau", "chauffe eau", "cumulus", "ballon d eau",
                "bouche", "deboucher", "siphon", "egout", "eau chaude", "eau froide", "pression d eau",
                "degat des eaux", "ca coule", "goutte", "joint", "eau$",
                // anglais
                "leak", "faucet", "tap$", "pipe", "toilet", "sink", "shower", "drain", "clog", "plumb", "water heater",
                "boiler", "flush",
                // arabe et darija
                "سباك", "تسرب", "تقطر", "حنفية", "صنبور", "انبوب", "مرحاض", "سخان", "مجاري", "بالوعة", "مياه", "ماء",
                "sebbak", "sbak", "robina", "lma$")));
        KEYWORDS.put("Électricité", normalizeAll(List.of(
                // francais
                "electri", "courant", "prise", "disjoncteur", "interrupteur", "ampoule", "lumiere", "lampe",
                "luminaire", "lustre", "spot", "neon", "cable", "fil$", "fils$", "rallonge", "tableau elec",
                "court-circuit", "court circuit", "panne de courant", "coupure", "compteur", "etincelle", "variateur",
                "sonnette", "interphone", "ca s allume pas", "plus de lumiere", "ca disjoncte", "ca saute",
                // anglais
                "electric", "lamp", "light", "bulb", "socket", "plug", "switch", "wire$", "wires$", "wiring", "circuit",
                "breaker", "power cut", "blackout", "outlet", "fuse", "chandelier",
                // arabe et darija
                "كهرباء", "كهربائي", "ضوء", "ضو", "مصباح", "لمبة", "قاطع", "تيار", "فيشة", "سلك", "كابل", "ثريا",
                "kahrba", "kahraba", "tricity", "lamba", "lampa", "dow$", "daw$", "fiche$")));
        KEYWORDS.put("Ménage", normalizeAll(List.of(
                // francais
                "menage", "nettoy", "nettoyage", "propre", "lavage", "vitre", "tapis", "canape", "repassage", "poussiere",
                "femme de menage", "aide menagere", "desinfect", "apres demenagement", "balai", "serpillere",
                "vaisselle", "sale$", "salete", "grand menage", "fin de chantier",
                // anglais
                "clean", "maid", "dust", "carpet", "sofa", "mop", "vacuum", "ironing", "dirty", "housekeep", "laundry",
                // arabe et darija
                "تنظيف", "نظافة", "منظفة", "زرابي", "تنضيف", "غسل", "كنس", "مكنسة", "غبار", "اوساخ",
                "tandif", "tanddif", "nadafa", "nddaf", "ndaf")));
        KEYWORDS.put("Réparation", normalizeAll(List.of(
                // francais
                "repar", "serrure", "porte", "fenetre", "machine a laver", "lave-linge", "lave linge", "frigo",
                "refrigerateur", "four$", "climatisation", "clim$", "electromenager", "meuble", "volet", "poignee",
                "charniere", "bricol", "casse", "cassé", "placard", "etagere", "rideau", "televis", "antenne",
                "parabole", "cle$", "verrou", "montage", "monter un", "accrocher", "perceuse",
                // anglais
                "repair", "fix$", "fixing", "broken", "door", "lock$", "window", "fridge", "washing machine", "oven",
                "air condition", "furniture", "handle", "hinge", "shelf", "curtain", "wardrobe", "tv$",
                // arabe et darija
                "إصلاح", "تصليح", "قفل", "ثلاجة", "غسالة", "كسر", "مكسور", "باب", "نافذة", "شباك", "خزانة", "فرن",
                "مكيف", "عطل", "خربان", "تعطل", "كلاسير", "tsliH", "mkasser", "kasser")));

        // Expressions vagues : elles orientent vers la reparation si rien de plus precis n'est trouve.
        GENERIC.put("Réparation", normalizeAll(List.of(
                "ne marche", "marche plus", "marche pas", "ne fonctionne", "fonctionne plus", "fonctionne pas",
                "en panne", "panne", "abime", "defectueu", "not working", "stopped working", "doesn t work",
                "doesn t working", "out of order", "problem", "probleme", "لا يعمل", "ما كيخدمش", "ما خدامش",
                "mkhrb", "makaykhdamch")));
    }

    private static final List<String> URGENT = normalizeAll(List.of("urgent", "urgence", "vite", "tout de suite",
            "maintenant", "immediatement", "des que possible", "inonde", "inondation", "emergency", "asap$", "right now",
            "عاجل", "الان", "بسرعة", "daba$", "db$"));

    private DiagnosticAssistant() {
    }

    public static Result analyze(String text, LocalDate today) {
        String normalized = normalize(text);
        String[] tokens = normalized.trim().isEmpty() ? new String[0] : normalized.trim().split(" ");

        String best = null;
        double bestScore = 0;
        for (Map.Entry<String, List<String>> entry : KEYWORDS.entrySet()) {
            double score = 0;
            for (String keyword : entry.getValue()) {
                if (matches(normalized, tokens, keyword)) {
                    score += 1;
                }
            }
            for (String keyword : GENERIC.getOrDefault(entry.getKey(), List.of())) {
                if (matches(normalized, tokens, keyword)) {
                    score += GENERIC_WEIGHT;
                }
            }
            if (score > bestScore) {
                best = entry.getKey();
                bestScore = score;
            }
        }

        boolean urgent = URGENT.stream().anyMatch(k -> matches(normalized, tokens, k));
        LocalDate date = null;
        if (containsAny(normalized, "apres demain", "day after tomorrow", "بعد غد", "ba3d ghda")) {
            date = today.plusDays(2);
        } else if (containsAny(normalized, " demain", " tomorrow", "غدا", " ghda", " ghadi")) {
            date = today.plusDays(1);
        } else if (urgent || containsAny(normalized, "aujourd", " today", "tonight", "ce soir", "اليوم", " lyoum")) {
            date = today;
        }
        return new Result(best, (int) Math.ceil(bestScore), urgent, date);
    }

    private static boolean containsAny(String normalized, String... needles) {
        for (String n : needles) {
            if (normalized.contains(n)) {
                return true;
            }
        }
        return false;
    }

    /** Mot entier si le mot-cle finit par '$', sinon debut de mot ; une faute d'une lettre est toleree. */
    private static boolean matches(String normalized, String[] tokens, String keyword) {
        boolean whole = keyword.endsWith("$");
        String key = whole ? keyword.substring(0, keyword.length() - 1) : keyword;
        if (whole ? normalized.contains(" " + key + " ") : normalized.contains(" " + key)) {
            return true;
        }
        // Tolerance aux fautes de frappe : seulement pour un mot-cle d'au moins 5 lettres, une seule lettre d'ecart.
        if (key.length() >= 5 && key.indexOf(' ') < 0) {
            for (String token : tokens) {
                if (token.length() >= 5 && Math.abs(token.length() - key.length()) <= 1 && withinOneEdit(token, key)) {
                    return true;
                }
                // "plomberi" ou "robinnets" : faute dans un mot plus long que la racine
                if (!whole && token.length() > key.length() && token.length() <= key.length() + 4
                        && withinOneEdit(token.substring(0, key.length()), key)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Vrai si les deux mots different d'au plus une insertion, suppression ou substitution. */
    static boolean withinOneEdit(String a, String b) {
        if (a.equals(b)) {
            return true;
        }
        int la = a.length();
        int lb = b.length();
        if (Math.abs(la - lb) > 1) {
            return false;
        }
        int i = 0;
        while (i < la && i < lb && a.charAt(i) == b.charAt(i)) {
            i++;
        }
        if (la == lb) {
            return a.substring(i + 1).equals(b.substring(i + 1));
        }
        return la > lb ? a.substring(i + 1).equals(b.substring(i)) : b.substring(i + 1).equals(a.substring(i));
    }

    private static List<String> normalizeAll(List<String> keywords) {
        List<String> out = new ArrayList<>();
        for (String k : keywords) {
            boolean whole = k.endsWith("$");
            String n = normalizeWord(whole ? k.substring(0, k.length() - 1) : k);
            out.add(whole ? n + "$" : n);
        }
        return out;
    }

    /** Minuscules, sans accents ni ponctuation, article arabe "ال" retire ; entoure d'espaces. */
    static String normalize(String text) {
        return " " + normalizeWord(text) + " ";
    }

    private static String normalizeWord(String text) {
        if (text == null) {
            return "";
        }
        String lower = text.toLowerCase(Locale.ROOT);
        String noAccents = Normalizer.normalize(lower, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String spaced = noAccents.replaceAll("[^\\p{L}\\p{Nd}]+", " ");
        String noArticle = (" " + spaced).replaceAll(" ال(?=\\p{IsArabic})", " ");
        return noArticle.trim();
    }
}
