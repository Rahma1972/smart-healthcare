package tn.enicarthage.health.telemetry.repository;

import tn.enicarthage.health.telemetry.domain.Mesure;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MesureRepository extends JpaRepository<Mesure, Long> {
    Optional<Mesure> findByCapteurIdAndHorodatage(String capteurId, Instant horodatage);

    Optional<Mesure> findFirstByPatientIdOrderByHorodatageDesc(String patientId);
}
