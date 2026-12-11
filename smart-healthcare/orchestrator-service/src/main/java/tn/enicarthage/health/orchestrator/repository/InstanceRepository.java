package tn.enicarthage.health.orchestrator.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;
import tn.enicarthage.health.orchestrator.domain.InstanceProcessus;
import tn.enicarthage.health.orchestrator.domain.StatutProcessus;

public interface InstanceRepository extends Repository<InstanceProcessus, String> {

    <S extends InstanceProcessus> S save(S instance);

    Optional<InstanceProcessus> findById(String alerteId);

    List<InstanceProcessus> findByStatutInAndProchaineTentativeLessThanEqualOrderByRecueLeAsc(
            Collection<StatutProcessus> statuts, Instant maintenant);

    List<InstanceProcessus> findByPatientIdAndStatutIn(String patientId,
                                                       Collection<StatutProcessus> statuts);

    List<InstanceProcessus> findTop100ByOrderByRecueLeDesc();
}
