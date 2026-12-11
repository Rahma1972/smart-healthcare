package tn.enicarthage.health.dashboard.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.enicarthage.health.dashboard.domain.Intervention;
import tn.enicarthage.health.dashboard.domain.StatutIntervention;

public interface InterventionRepository extends JpaRepository<Intervention, String> {
    Optional<Intervention> findFirstByPatientIdAndStatutNot(String patientId,
                                                            StatutIntervention statut);
}
