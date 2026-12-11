package tn.enicarthage.health.dossier.repository;

import tn.enicarthage.health.dossier.domain.ActeMedical;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActeMedicalRepository extends JpaRepository<ActeMedical, Long> {
    List<ActeMedical> findByPatient_IdAndDateSoinBetweenOrderByDateSoinDesc(
            String patientId, LocalDate debut, LocalDate fin);
}
