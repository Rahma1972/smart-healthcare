package tn.enicarthage.health.portal.repository;

import tn.enicarthage.health.portal.domain.Creneau;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreneauRepository extends JpaRepository<Creneau, Long> {
    List<Creneau> findByDisponibleTrueAndDebutBetweenOrderByDebut(LocalDateTime du, LocalDateTime au);

    List<Creneau> findByMedecin_IdAndDebutBetween(String medecinId, LocalDateTime du, LocalDateTime au);
}
