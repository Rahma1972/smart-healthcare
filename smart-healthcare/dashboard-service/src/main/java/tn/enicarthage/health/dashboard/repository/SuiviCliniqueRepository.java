package tn.enicarthage.health.dashboard.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.enicarthage.health.dashboard.domain.SuiviClinique;

public interface SuiviCliniqueRepository extends JpaRepository<SuiviClinique, String> {
}
