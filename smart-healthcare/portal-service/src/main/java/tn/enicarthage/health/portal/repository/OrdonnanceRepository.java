package tn.enicarthage.health.portal.repository;

import tn.enicarthage.health.portal.domain.Ordonnance;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrdonnanceRepository extends JpaRepository<Ordonnance, Long> {
    List<Ordonnance> findByPatient_IdOrderByDateEmissionDesc(String patientId);
}
