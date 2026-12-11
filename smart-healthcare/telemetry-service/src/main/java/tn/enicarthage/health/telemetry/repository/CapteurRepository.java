package tn.enicarthage.health.telemetry.repository;

import tn.enicarthage.health.telemetry.domain.Capteur;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CapteurRepository extends JpaRepository<Capteur, String> {
    Optional<Capteur> findByEmpreinteCle(String empreinteCle);
}
