package com.thropic.talki.scoring.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

/** SB2-03: el 401 sale en inglés por defecto y en español si Accept-Language empieza por es. */
class JwtAuthenticationFilterTest {

    private static final String SECRET = "test-secret-for-scoring-service-at-least-32-bytes";

    private final ObjectMapper json = new ObjectMapper();
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(json, SECRET);

    @Test
    void withoutToken_shouldAnswerInEnglishByDefault() throws Exception {
        JsonNode body = rejectedBody(null);

        assertThat(body.get("code").asText()).isEqualTo("UNAUTHENTICATED");
        assertThat(body.get("message").asText()).isEqualTo("A valid token is required");
    }

    @Test
    void withoutToken_andSpanishAcceptLanguage_shouldAnswerInSpanish() throws Exception {
        JsonNode body = rejectedBody("es-419");

        assertThat(body.get("code").asText()).isEqualTo("UNAUTHENTICATED");
        assertThat(body.get("message").asText()).isEqualTo("Se requiere un token válido");
    }

    @Test
    void invalidToken_andPeruvianSpanish_shouldAnswerInSpanish() throws Exception {
        MockHttpServletRequest request = request("es-PE");
        request.addHeader("Authorization", "Bearer not-a-jwt");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(json.readTree(response.getContentAsString()).get("message").asText())
                .isEqualTo("Se requiere un token válido");
    }

    private JsonNode rejectedBody(String acceptLanguage) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request(acceptLanguage), response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(401);
        return json.readTree(response.getContentAsString());
    }

    private static MockHttpServletRequest request(String acceptLanguage) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v1/reports/session-1");
        if (acceptLanguage != null) {
            request.addHeader("Accept-Language", acceptLanguage);
        }
        return request;
    }
}
