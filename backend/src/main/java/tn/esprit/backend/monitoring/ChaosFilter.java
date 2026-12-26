package tn.esprit.backend.monitoring;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * BONUS - Chaos Engineering : simule une "mauvaise version" de l'application.
 * CHAOS_TAUX_ERREUR=60 -> 60 requetes sur 100 echouent en erreur 500.
 * Valeur par defaut 0 : le filtre ne fait rien. /actuator n'est jamais perturbe.
 */
@Component
public class ChaosFilter extends OncePerRequestFilter {

    private final int tauxErreur;
    private final AtomicInteger compteur = new AtomicInteger();

    public ChaosFilter(@Value("${chaos.taux.erreur:0}") int tauxErreur) {
        this.tauxErreur = tauxErreur;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return tauxErreur <= 0 || request.getRequestURI().startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        // Pas de hasard : le pas de 37 melange les echecs et les reussites
        int rang = Math.floorMod(compteur.getAndIncrement() * 37, 100);
        if (rang < tauxErreur) {
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Panne simulee (chaos)");
            return;
        }
        chain.doFilter(request, response);
    }
}
