package tn.enicarthage.health.dossier.repository;

import tn.enicarthage.health.dossier.domain.Patient;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PatientRepository extends JpaRepository<Patient, String> {
}
