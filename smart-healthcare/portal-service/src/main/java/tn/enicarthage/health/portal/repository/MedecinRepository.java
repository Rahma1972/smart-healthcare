package tn.enicarthage.health.portal.repository;

import tn.enicarthage.health.portal.domain.Medecin;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedecinRepository extends JpaRepository<Medecin, String> {
}
