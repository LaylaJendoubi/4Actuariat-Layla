package tn.esprit.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.esprit.backend.entity.ProjetDetaille;

import java.util.List;

public interface ProjetDetailleRepository extends JpaRepository<ProjetDetaille, Long> {
    List<ProjetDetaille> findByProjetId(Long projetId);

    /** Budget global : somme des couts provisoires (0 si aucun projet detaille). */
    @Query("select coalesce(sum(p.coutProvisoire), 0.0) from ProjetDetaille p")
    Double budgetTotal();
}
