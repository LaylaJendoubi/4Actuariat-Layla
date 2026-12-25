package tn.esprit.backend.monitoring;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.esprit.backend.repository.EquipeRepository;
import tn.esprit.backend.repository.ProjetDetailleRepository;
import tn.esprit.backend.repository.ProjetRepository;

/**
 * Metriques METIER : nombre de projets, d'equipes, et budget total.
 * Les valeurs sont relues toutes les 15 s puis gardees en memoire : si MySQL
 * tombe, les metriques continuent de repondre et l'alerte peut partir.
 */
@Component
public class MetriquesMetier {

    private static final Logger LOG = LoggerFactory.getLogger(MetriquesMetier.class);

    private final ProjetRepository projetRepository;
    private final EquipeRepository equipeRepository;
    private final ProjetDetailleRepository projetDetailleRepository;

    private volatile double projets;
    private volatile double equipes;
    private volatile double budget;
    private volatile double baseDisponible = 1;

    public MetriquesMetier(MeterRegistry registry, ProjetRepository projetRepository,
                           EquipeRepository equipeRepository,
                           ProjetDetailleRepository projetDetailleRepository) {
        this.projetRepository = projetRepository;
        this.equipeRepository = equipeRepository;
        this.projetDetailleRepository = projetDetailleRepository;

        Gauge.builder("appgestion.projets.nombre", this, m -> m.projets)
                .description("Nombre de projets enregistres").register(registry);
        Gauge.builder("appgestion.equipes.nombre", this, m -> m.equipes)
                .description("Nombre d'equipes enregistrees").register(registry);
        Gauge.builder("appgestion.budget.dinars", this, m -> m.budget)
                .description("Somme des couts provisoires des projets").register(registry);
        Gauge.builder("appgestion.base.disponible", this, m -> m.baseDisponible)
                .description("1 si MySQL repond, 0 sinon").register(registry);
    }

    @Scheduled(fixedDelay = 15_000)
    public void rafraichir() {
        try {
            projets = projetRepository.count();
            equipes = equipeRepository.count();
            budget = projetDetailleRepository.budgetTotal();
            baseDisponible = 1;
        } catch (RuntimeException e) {
            baseDisponible = 0;
            LOG.warn("MySQL ne repond pas : {}", e.getMessage());
        }
    }
}
