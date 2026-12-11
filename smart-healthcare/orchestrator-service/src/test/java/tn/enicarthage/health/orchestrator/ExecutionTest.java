package tn.enicarthage.health.orchestrator;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import tn.enicarthage.health.orchestrator.domain.AlerteRecue;
import tn.enicarthage.health.orchestrator.domain.Gravite;
import tn.enicarthage.health.orchestrator.service.EcouteAlertes;
import tn.enicarthage.health.orchestrator.service.Moteur;
import tn.enicarthage.health.orchestrator.service.PolitiqueReprise;
import tn.enicarthage.health.orchestrator.service.ProcessusPriseEnCharge;

/** Réception, files d'exécution et surveillance, avec de vrais fils d'exécution. */
class ExecutionTest {
    private static final Duration COURT = Duration.ofMillis(20);

    private final Doubles.Instances instances = new Doubles.Instances();
    private final Doubles.Portail portail = new Doubles.Portail();
    private final Doubles.Tableau tableau = new Doubles.Tableau();
    private final Doubles.Telemetrie telemetrie = new Doubles.Telemetrie();
    private final ProcessusPriseEnCharge processus = new ProcessusPriseEnCharge(instances,
            new Doubles.Dossier(), portail, tableau, telemetrie,
            new PolitiqueReprise(List.of(COURT), COURT), Clock.systemUTC());
    private final Moteur moteur = new Moteur(processus, 2, COURT);
    private final EcouteAlertes ecoute = new EcouteAlertes(telemetrie, processus, moteur, COURT);

    @AfterEach
    void arreter() {
        ecoute.arreter();
        moteur.arreter();
    }

    @Test
    void uneAlerteDiffuseeEstTraiteeJusquALAcquittement() throws Exception {
        ecoute.demarrer();

        telemetrie.abonnes.get(0)
                .accept(new AlerteRecue("A1", "PAT-0001", Gravite.CRITIQUE, "Chute"));

        attendre(() -> telemetrie.acquittements.contains("A1"));
        assertThat(portail.ambulances).containsOnlyKeys("A1");
    }

    @Test
    void laSurveillanceRelanceUneInstanceEnAttente() throws Exception {
        tableau.arrete = true;
        processus.recevoir(new AlerteRecue("A1", "PAT-0001", Gravite.CRITIQUE, "Chute"));
        moteur.demarrer();
        attendre(() -> portail.ambulances.containsKey("A1"));

        tableau.arrete = false;

        attendre(() -> telemetrie.acquittements.contains("A1"));
    }

    @Test
    void apresUneCoupureLAbonnementEstRouvert() throws Exception {
        ecoute.demarrer();

        telemetrie.erreurs.get(0).accept(new IllegalStateException("coupure"));

        attendre(() -> telemetrie.abonnes.size() == 2);
    }

    private static void attendre(BooleanSupplier condition) throws InterruptedException {
        long fin = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (!condition.getAsBoolean()) {
            assertThat(System.nanoTime()).as("délai dépassé").isLessThan(fin);
            Thread.sleep(10);
        }
    }
}
