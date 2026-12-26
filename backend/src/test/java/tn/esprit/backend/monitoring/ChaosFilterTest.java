package tn.esprit.backend.monitoring;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChaosFilterTest {

    private final HttpServletRequest requete = mock(HttpServletRequest.class);
    private final HttpServletResponse reponse = mock(HttpServletResponse.class);
    private final FilterChain suite = mock(FilterChain.class);

    @Test
    void desactiveParDefautEtJamaisSurActuator() {
        when(requete.getRequestURI()).thenReturn("/projet/all");
        assertTrue(new ChaosFilter(0).shouldNotFilter(requete));
        assertFalse(new ChaosFilter(50).shouldNotFilter(requete));
        when(requete.getRequestURI()).thenReturn("/actuator/health");
        assertTrue(new ChaosFilter(50).shouldNotFilter(requete));
    }

    @Test
    void a100PourcentToutesLesRequetesEchouent() throws Exception {
        new ChaosFilter(100).doFilterInternal(requete, reponse, suite);
        verify(reponse).sendError(eq(500), anyString());
        verify(suite, never()).doFilter(any(), any());
    }

    @Test
    void a0PourcentLaRequetePasse() throws Exception {
        new ChaosFilter(0).doFilterInternal(requete, reponse, suite);
        verify(suite).doFilter(requete, reponse);
    }
}
