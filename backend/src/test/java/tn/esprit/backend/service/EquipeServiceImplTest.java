package tn.esprit.backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.repository.EntrepriseRepository;
import tn.esprit.backend.repository.EquipeRepository;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.impl.EquipeServiceImpl;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EquipeServiceImplTest {

    // Faux repositories : aucune base de donnees n'est utilisee
    private final EquipeRepository equipes = mock(EquipeRepository.class);
    private final EntrepriseRepository entreprises = mock(EntrepriseRepository.class);
    private final ProjetRepository projets = mock(ProjetRepository.class);
    private EquipeServiceImpl service;

    @BeforeEach
    void preparer() {
        service = new EquipeServiceImpl(equipes, entreprises, projets);
        when(equipes.save(any(Equipe.class))).thenAnswer(appel -> appel.getArgument(0));
    }

    @Test
    void affecteUneEquipeAUneEntreprise() {
        Entreprise esprit = new Entreprise();
        when(equipes.findById(1L)).thenReturn(Optional.of(new Equipe()));
        when(entreprises.findById(2L)).thenReturn(Optional.of(esprit));

        assertSame(esprit, service.assignEquipeToEntreprise(1L, 2L).getEntreprise());
    }

    @Test
    void affecteUneEquipeAUnProjet() {
        when(equipes.findById(1L)).thenReturn(Optional.of(new Equipe()));
        when(projets.findById(5L)).thenReturn(Optional.of(new Projet()));

        assertEquals(1, service.assignEquipeToProjet(1L, 5L).getProjets().size());
    }

    @Test
    void repond404SiLEquipeNExistePas() {
        ResponseStatusException erreur = assertThrows(ResponseStatusException.class,
                () -> service.assignEquipeToEntreprise(999L, 2L));

        assertEquals(404, erreur.getStatusCode().value());
    }
}
