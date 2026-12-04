package com.thropic.talki.scoring.infrastructure.i18n;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class MessagesTest {

    private static final String ENGLISH = "A valid token is required";
    private static final String SPANISH = "Se requiere un token válido";

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"en", "en-US", "fr-FR", "*", "en-US,es;q=0.9", "es;q=0, en", "not a language;;;"})
    void withoutSpanishPreference_shouldAnswerInEnglish(String header) {
        assertThat(Messages.forAcceptLanguage(header).get(Messages.Key.UNAUTHENTICATED)).isEqualTo(ENGLISH);
    }

    @ParameterizedTest
    @ValueSource(strings = {"es", "es-419", "es-PE", "ES-pe", "es-419,es;q=0.9,en;q=0.8", "en;q=0.5, es-PE"})
    void withSpanishPreference_shouldAnswerInSpanish(String header) {
        assertThat(Messages.forAcceptLanguage(header).get(Messages.Key.UNAUTHENTICATED)).isEqualTo(SPANISH);
    }

    @Test
    void forRequest_shouldReadTheAcceptLanguageHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        assertThat(Messages.forRequest(request).get(Messages.Key.REPORT_NOT_AVAILABLE))
                .isEqualTo("The report does not exist or is not available for this user");

        request.addHeader("Accept-Language", "es-419");
        assertThat(Messages.forRequest(request).get(Messages.Key.REPORT_NOT_AVAILABLE))
                .isEqualTo("El reporte no existe o no está disponible para este usuario");
    }

    @Test
    void everyKey_shouldHaveATextInBothLanguages() {
        for (Messages.Key key : Messages.Key.values()) {
            assertThat(Messages.forAcceptLanguage("en").get(key, "x")).as(key.name()).isNotBlank();
            assertThat(Messages.forAcceptLanguage("es").get(key, "x")).as(key.name()).isNotBlank();
        }
    }
}
