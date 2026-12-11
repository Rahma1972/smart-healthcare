package tn.enicarthage.health.orchestrator.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;
import tn.enicarthage.health.orchestrator.domain.InstanceProcessus;
import tn.enicarthage.health.orchestrator.domain.StatutProcessus;

/** Seules les opérations utiles au processus sont exposées. */
public interface InstanceRepository extends Repository<InstanceProcessus, String> {

    <S extends InstanceProcessus> S save(S instance);

    Optional<InstanceProcessus> findById(String alerteId);

    /** Instances à exécuter, la plus ancienne en premier. */
    List<InstanceProcessus> findByStatutInAndProchaineTentativeLessThanEqualOrderByRecueLeAsc(
            Collection<StatutProcessus> statuts, Instant maintenant);

    List<InstanceProcessus> findByPatientIdAndStatutIn(String patientId,
                                                       Collection<StatutProcessus> statuts);

    /** Consultation : les cent instances les plus récentes. */
    List<InstanceProcessus> findTop100ByOrderByRecueLeDesc();
}
