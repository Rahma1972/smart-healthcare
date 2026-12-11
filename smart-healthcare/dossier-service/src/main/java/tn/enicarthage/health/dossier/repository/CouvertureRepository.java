package tn.enicarthage.health.dossier.repository;

import tn.enicarthage.health.dossier.domain.Couverture;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CouvertureRepository extends JpaRepository<Couverture, Long> {
    List<Couverture> findByPatient_Id(String patientId);
}
