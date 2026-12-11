package tn.enicarthage.health.orchestrator;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tn.enicarthage.health.orchestrator.domain.AlerteRecue;
import tn.enicarthage.health.orchestrator.domain.Gravite;
import tn.enicarthage.health.orchestrator.domain.InstanceProcessus;
import tn.enicarthage.health.orchestrator.domain.StatutProcessus;
import tn.enicarthage.health.orchestrator.repository.InstanceRepository;

/**
 * Démarrage complet : configuration, clients et requêtes JPA. Toutes les adresses sont
 * neutralisées pour ne jamais agir sur des services réellement lancés.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:orchestrateur;DB_CLOSE_DELAY=-1",
        "services.dossier.url=http://localhost:1/ws/dossier",
        "services.portail.url=http://localhost:1",
        "services.tableau-de-bord.url=http://localhost:1/graphql",
        "services.telemetrie.adresse=localhost:1",
        "services.auth.url=http://localhost:1",
        "orchestrateur.cadence=1h"})
class OrchestratorApplicationTest {

    @Autowired
    private InstanceRepository instances;

    @Test
    void uneInstanceEnregistreeEstRetrouveeParLesDeuxRecherches() {
        Instant maintenant = Instant.now();
        instances.save(new InstanceProcessus(
                new AlerteRecue("A1", "PAT-0001", Gravite.CRITIQUE, "Chute"),
                maintenant.plusSeconds(3600)));
        List<StatutProcessus> actifs =
                List.of(StatutProcessus.EN_COURS, StatutProcessus.EN_ATTENTE);

        assertThat(instances.findById("A1")).isPresent();
        assertThat(instances.findByPatientIdAndStatutIn("PAT-0001", actifs)).hasSize(1);
        assertThat(instances.findByStatutInAndProchaineTentativeLessThanEqualOrderByRecueLeAsc(
                actifs, maintenant)).isEmpty();
        assertThat(instances.findByStatutInAndProchaineTentativeLessThanEqualOrderByRecueLeAsc(
                actifs, maintenant.plusSeconds(7200))).hasSize(1);
    }
}
