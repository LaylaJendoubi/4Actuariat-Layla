package tn.esprit.backend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;
import tn.esprit.backend.repository.EntrepriseRepository;
import tn.esprit.backend.repository.EquipeRepository;
import tn.esprit.backend.repository.ProjetDetailleRepository;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.impl.EntrepriseServiceImpl;
import tn.esprit.backend.service.impl.EquipeServiceImpl;
import tn.esprit.backend.service.impl.ProjetDetailleServiceImpl;
import tn.esprit.backend.service.impl.ProjetServiceImpl;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Vrais controleurs + vrais services ; seule la base de donnees est simulee. */
class ControllersTest {

    private final EntrepriseRepository entreprises = mock(EntrepriseRepository.class);
    private final EquipeRepository equipes = mock(EquipeRepository.class);
    private final ProjetRepository projets = mock(ProjetRepository.class);
    private final ProjetDetailleRepository details = mock(ProjetDetailleRepository.class);

    private final EntrepriseController entrepriseApi =
            new EntrepriseController(new EntrepriseServiceImpl(entreprises));
    private final EquipeController equipeApi =
            new EquipeController(new EquipeServiceImpl(equipes, entreprises, projets));
    private final ProjetController projetApi =
            new ProjetController(new ProjetServiceImpl(projets));
    private final ProjetDetailleController detailApi =
            new ProjetDetailleController(new ProjetDetailleServiceImpl(details, projets));

    @Test
    void entreprise() {
        Entreprise esprit = new Entreprise();
        when(entreprises.save(esprit)).thenReturn(esprit);
        when(entreprises.findById(1L)).thenReturn(Optional.of(esprit));
        when(entreprises.findAll()).thenReturn(List.of(esprit));

        assertSame(esprit, entrepriseApi.addEntreprise(esprit));
        assertSame(esprit, entrepriseApi.updateEntreprise(esprit));
        assertSame(esprit, entrepriseApi.getEntrepriseById(1L));
        assertNull(entrepriseApi.getEntrepriseById(99L));
        assertEquals(1, entrepriseApi.getAllEntreprises().size());
        entrepriseApi.deleteEntreprise(1L);
        verify(entreprises).deleteById(1L);
    }

    @Test
    void equipe() {
        Equipe equipe = new Equipe();
        Entreprise esprit = new Entreprise();
        when(equipes.save(equipe)).thenReturn(equipe);
        when(equipes.findById(1L)).thenReturn(Optional.of(equipe));
        when(equipes.findAll()).thenReturn(List.of(equipe));
        when(equipes.findByEntrepriseId(2L)).thenReturn(List.of(equipe));
        when(entreprises.findById(2L)).thenReturn(Optional.of(esprit));
        when(projets.findById(3L)).thenReturn(Optional.of(new Projet()));

        assertSame(equipe, equipeApi.addEquipe(equipe));
        assertSame(equipe, equipeApi.updateEquipe(equipe));
        assertSame(equipe, equipeApi.getEquipeById(1L));
        assertEquals(1, equipeApi.getAllEquipes().size());
        assertEquals(1, equipeApi.getEquipesByEntreprise(2L).size());
        assertSame(esprit, equipeApi.assignEquipeToEntreprise(1L, 2L).getEntreprise());
        assertEquals(1, equipeApi.assignEquipeToProjet(1L, 3L).getProjets().size());
        equipeApi.deleteEquipe(1L);
        verify(equipes).deleteById(1L);
    }

    @Test
    void projet() {
        Projet projet = new Projet();
        when(projets.save(projet)).thenReturn(projet);
        when(projets.findById(1L)).thenReturn(Optional.of(projet));
        when(projets.findAll()).thenReturn(List.of(projet));

        assertSame(projet, projetApi.addProjet(projet));
        assertSame(projet, projetApi.updateProjet(projet));
        assertSame(projet, projetApi.getProjetById(1L));
        assertEquals(1, projetApi.getAllProjets().size());
        projetApi.deleteProjet(1L);
        verify(projets).deleteById(1L);
    }

    @Test
    void projetDetaille() {
        ProjetDetaille detail = new ProjetDetaille();
        Projet projet = new Projet();
        when(details.save(detail)).thenReturn(detail);
        when(details.findById(1L)).thenReturn(Optional.of(detail));
        when(details.findAll()).thenReturn(List.of(detail));
        when(details.findByProjetId(2L)).thenReturn(List.of(detail));
        when(projets.findById(2L)).thenReturn(Optional.of(projet));

        assertSame(detail, detailApi.addProjetDetaille(detail));
        assertSame(detail, detailApi.updateProjetDetaille(detail));
        assertSame(detail, detailApi.getProjetDetailleById(1L));
        assertEquals(1, detailApi.getAllProjetsDetailles().size());
        assertEquals(1, detailApi.getProjetDetaillesByProjet(2L).size());
        assertSame(projet, detailApi.assignProjetDetailleToProjet(1L, 2L).getProjet());
        detailApi.deleteProjetDetaille(1L);
        verify(details).deleteById(1L);
    }

    @Test
    void affecterUnElementInexistantRepond404() {
        when(equipes.findById(1L)).thenReturn(Optional.of(new Equipe()));
        when(details.findById(1L)).thenReturn(Optional.of(new ProjetDetaille()));

        assertThrows(ResponseStatusException.class, () -> equipeApi.assignEquipeToProjet(1L, 99L));
        assertThrows(ResponseStatusException.class, () -> equipeApi.assignEquipeToEntreprise(1L, 99L));
        assertThrows(ResponseStatusException.class, () -> detailApi.assignProjetDetailleToProjet(99L, 1L));
        assertThrows(ResponseStatusException.class, () -> detailApi.assignProjetDetailleToProjet(1L, 99L));
    }
}
