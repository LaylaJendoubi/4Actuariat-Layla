package tn.esprit.backend.monitoring;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import tn.esprit.backend.repository.EquipeRepository;
import tn.esprit.backend.repository.ProjetDetailleRepository;
import tn.esprit.backend.repository.ProjetRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MetriquesMetierTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final ProjetRepository projets = mock(ProjetRepository.class);
    private final EquipeRepository equipes = mock(EquipeRepository.class);
    private final ProjetDetailleRepository details = mock(ProjetDetailleRepository.class);
    private final MetriquesMetier metriques = new MetriquesMetier(registry, projets, equipes, details);

    @Test
    void publieLesValeursPuisSignaleLaPanneDeLaBase() {
        when(projets.count()).thenReturn(4L);
        when(equipes.count()).thenReturn(2L);
        when(details.budgetTotal()).thenReturn(120_000.0);
        metriques.rafraichir();
        assertEquals(4, valeur("appgestion.projets.nombre"));
        assertEquals(2, valeur("appgestion.equipes.nombre"));
        assertEquals(120_000, valeur("appgestion.budget.dinars"));
        assertEquals(1, valeur("appgestion.base.disponible"));

        when(projets.count()).thenThrow(new IllegalStateException("MySQL arrete"));
        metriques.rafraichir();
        assertEquals(0, valeur("appgestion.base.disponible"));
        assertEquals(120_000, valeur("appgestion.budget.dinars"));
    }

    private double valeur(String nom) {
        return registry.get(nom).gauge().value();
    }
}
