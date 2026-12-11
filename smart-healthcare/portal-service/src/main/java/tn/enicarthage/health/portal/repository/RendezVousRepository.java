package tn.enicarthage.health.portal.repository;

import tn.enicarthage.health.portal.domain.RendezVous;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RendezVousRepository extends JpaRepository<RendezVous, Long> {
    List<RendezVous> findByPatient_IdOrderByCreneauDebut(String patientId);

    Optional<RendezVous> findByAlerteId(String alerteId);
}
