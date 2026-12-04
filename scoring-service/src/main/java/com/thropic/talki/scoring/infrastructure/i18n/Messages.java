package com.thropic.talki.scoring.infrastructure.i18n;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Mensajes de error visibles para el cliente en dos idiomas (SB2-03).
 *
 * <p>Inglés por defecto. Español latinoamericano (es-419) cuando la cabecera
 * {@code Accept-Language} prefiere un idioma {@code es} (es, es-419, es-PE...).
 * El {@code code} de los errores no cambia: solo el texto de {@code message}.
 */
public final class Messages {

    /** Claves de los mensajes traducidos. */
    public enum Key {
        UNAUTHENTICATED,
        REPORT_NOT_AVAILABLE,
        ANALYSIS_PENDING,
        ANALYSIS_FAILED,
        MISSING_PARAMETER,
        DUPLICATE_RESOURCE,
        INTERNAL_ERROR
    }

    private static final Map<Key, String> ENGLISH = Map.of(
            Key.UNAUTHENTICATED, "A valid token is required",
            Key.REPORT_NOT_AVAILABLE, "The report does not exist or is not available for this user",
            Key.ANALYSIS_PENDING, "The practice analysis is still in progress",
            Key.ANALYSIS_FAILED, "The analysis failed and no score was generated",
            Key.MISSING_PARAMETER, "Missing parameter %s",
            Key.DUPLICATE_RESOURCE, "Resource already exists",
            Key.INTERNAL_ERROR, "Unexpected error occurred");

    private static final Map<Key, String> SPANISH = Map.of(
            Key.UNAUTHENTICATED, "Se requiere un token válido",
            Key.REPORT_NOT_AVAILABLE, "El reporte no existe o no está disponible para este usuario",
            Key.ANALYSIS_PENDING, "El análisis de la práctica sigue en proceso",
            Key.ANALYSIS_FAILED, "El análisis falló y no se generó una puntuación",
            Key.MISSING_PARAMETER, "Falta el parámetro %s",
            Key.DUPLICATE_RESOURCE, "El recurso ya existe",
            Key.INTERNAL_ERROR, "Ocurrió un error inesperado");

    private static final Messages EN = new Messages(ENGLISH);
    private static final Messages ES = new Messages(SPANISH);

    private final Map<Key, String> texts;

    private Messages(Map<Key, String> texts) {
        this.texts = texts;
    }

    /** Mensajes en el idioma que pide la request; inglés si no hay request o cabecera. */
    public static Messages forRequest(HttpServletRequest request) {
        return forAcceptLanguage(request == null ? null : request.getHeader("Accept-Language"));
    }

    /**
     * Elige por la preferencia de mayor peso entre inglés y español. Una cabecera
     * inválida, vacía o con otros idiomas cae en inglés.
     */
    public static Messages forAcceptLanguage(String acceptLanguage) {
        if (acceptLanguage == null || acceptLanguage.isBlank()) {
            return EN;
        }
        List<Locale.LanguageRange> ranges;
        try {
            ranges = Locale.LanguageRange.parse(acceptLanguage);
        } catch (IllegalArgumentException e) {
            return EN;
        }
        for (Locale.LanguageRange range : ranges) {
            if (range.getWeight() <= 0) {
                continue;
            }
            String tag = range.getRange().toLowerCase(Locale.ROOT);
            if (tag.equals("es") || tag.startsWith("es-")) {
                return ES;
            }
            if (tag.equals("en") || tag.startsWith("en-") || tag.equals("*")) {
                return EN;
            }
        }
        return EN;
    }

    public String get(Key key, Object... args) {
        String text = texts.get(key);
        return args.length == 0 ? text : String.format(text, args);
    }
}
