package tn.enicarthage.health.telemetry.repository;

import tn.enicarthage.health.telemetry.domain.Alerte;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlerteRepository extends JpaRepository<Alerte, String> {
    List<Alerte> findByPatientIdAndDerniereAnomalieAfter(String patientId, Instant seuil);

    List<Alerte> findByAcquitteeFalseOrderByCreeeLeAsc();

    List<Alerte> findByPatientIdOrderByCreeeLeDesc(String patientId, Limit limite);

    List<Alerte> findByOrderByCreeeLeDesc(Limit limite);
}
