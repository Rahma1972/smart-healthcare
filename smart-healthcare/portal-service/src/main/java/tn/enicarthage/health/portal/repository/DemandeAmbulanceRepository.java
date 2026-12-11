package tn.enicarthage.health.portal.repository;

import tn.enicarthage.health.portal.domain.DemandeAmbulance;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DemandeAmbulanceRepository extends JpaRepository<DemandeAmbulance, Long> {
    Optional<DemandeAmbulance> findByAlerteId(String alerteId);
}
