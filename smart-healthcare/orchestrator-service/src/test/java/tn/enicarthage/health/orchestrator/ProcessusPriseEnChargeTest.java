package tn.enicarthage.health.orchestrator;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import tn.enicarthage.health.orchestrator.domain.AlerteRecue;
import tn.enicarthage.health.orchestrator.domain.Couverture;
import tn.enicarthage.health.orchestrator.domain.Etape;
import tn.enicarthage.health.orchestrator.domain.Fiche;
import tn.enicarthage.health.orchestrator.domain.Gravite;
import tn.enicarthage.health.orchestrator.domain.InstanceProcessus;
import tn.enicarthage.health.orchestrator.domain.StatutCouverture;
import tn.enicarthage.health.orchestrator.domain.StatutIntervention;
import tn.enicarthage.health.orchestrator.domain.StatutProcessus;
import tn.enicarthage.health.orchestrator.domain.TypeIntervention;
import tn.enicarthage.health.orchestrator.service.PolitiqueReprise;
import tn.enicarthage.health.orchestrator.service.ProcessusPriseEnCharge;

/** Les règles du processus et les réactions aux pannes, sans Spring ni réseau. */
class ProcessusPriseEnChargeTest {
    private static final String PATIENT = "PAT-0001";
    private static final Duration SECONDE = Duration.ofSeconds(1);
    private static final Duration REPRISE = Duration.ofSeconds(30);

    private final Doubles.HorlogeReglable horloge = new Doubles.HorlogeReglable();
    private final Doubles.Instances instances = new Doubles.Instances();
    private final Doubles.Dossier dossier = new Doubles.Dossier();
    private final Doubles.Portail portail = new Doubles.Portail();
    private final Doubles.Tableau tableau = new Doubles.Tableau();
    private final Doubles.Telemetrie telemetrie = new Doubles.Telemetrie();
    private ProcessusPriseEnCharge processus = nouveauProcessus();

    private ProcessusPriseEnCharge nouveauProcessus() {
        PolitiqueReprise politique = new PolitiqueReprise(
                List.of(SECONDE, Duration.ofSeconds(2), Duration.ofSeconds(4)), REPRISE);
        return new ProcessusPriseEnCharge(instances, dossier, portail, tableau, telemetrie,
                politique, horloge);
    }

    @Test
    void uneAlerteCritiqueEnvoieUneAmbulancePuisEstAcquittee() {
        InstanceProcessus p = traiter("A1", Gravite.CRITIQUE);

        assertThat(dossier.actes).containsExactly("URG-DOM");
        assertThat(portail.ambulances).containsOnlyKeys("A1");
        assertThat(portail.rendezVous).isEmpty();
        Fiche fiche = tableau.unique(PATIENT);
        assertThat(fiche.type()).isEqualTo(TypeIntervention.AMBULANCE);
        assertThat(fiche.statut()).isEqualTo(StatutIntervention.OUVERTE);
        assertThat(fiche.couverture()).isEqualTo(StatutCouverture.VALIDEE);
        assertThat(fiche.referenceExterne()).isEqualTo("AMB-1");
        assertThat(telemetrie.acquittements).containsExactly("A1");
        assertThat(p.getStatut()).isEqualTo(StatutProcessus.TERMINE);
        assertThat(p.getEtape()).isEqualTo(Etape.ACQUITTEE);
    }

    @Test
    void uneAlerteModereeReserveUnRendezVousUrgent() {
        traiter("A1", Gravite.MODEREE);

        assertThat(dossier.actes).containsExactly("CONS-URG");
        assertThat(portail.rendezVous).containsOnlyKeys("A1");
        assertThat(portail.ambulances).isEmpty();
        assertThat(tableau.unique(PATIENT).type()).isEqualTo(TypeIntervention.RENDEZ_VOUS);
    }

    @Test
    void lAssuranceEnPanneNeBloquePasLUrgence() {
        dossier.arrete = true;

        InstanceProcessus p = traiter("A1", Gravite.CRITIQUE);

        assertThat(tableau.unique(PATIENT).couverture())
                .isEqualTo(StatutCouverture.A_REGULARISER);
        assertThat(portail.ambulances).hasSize(1);
        assertThat(p.getStatut()).isEqualTo(StatutProcessus.TERMINE);
    }

    @Test
    void desDroitsFermesSontSignalesSansBloquer() {
        dossier.reponse = Couverture.aRegulariser("Aucune couverture active");

        traiter("A1", Gravite.CRITIQUE);

        assertThat(tableau.unique(PATIENT).couverture())
                .isEqualTo(StatutCouverture.A_REGULARISER);
        assertThat(portail.ambulances).hasSize(1);
    }

    @Test
    void portailEnPanneTroisEssaisPuisFicheIncompletePuisReprise() {
        portail.arrete = true;
        traiter("A1", Gravite.CRITIQUE);

        attendreEtExecuter("A1", SECONDE);
        attendreEtExecuter("A1", Duration.ofSeconds(2));
        assertThat(portail.appels).isEqualTo(3);
        assertThat(tableau.fiches).isEmpty();

        attendreEtExecuter("A1", Duration.ofSeconds(4));
        assertThat(portail.appels).isEqualTo(4);
        Fiche incomplete = tableau.unique(PATIENT);
        assertThat(incomplete.statut()).isEqualTo(StatutIntervention.INCOMPLETE);
        assertThat(incomplete.referenceExterne()).isNull();
        assertThat(telemetrie.acquittements).isEmpty();

        // La panne dure : la fiche n'est pas republiée à chaque tentative
        attendreEtExecuter("A1", REPRISE);
        assertThat(tableau.ecritures).isEqualTo(1);

        portail.arrete = false;
        attendreEtExecuter("A1", REPRISE);
        Fiche finale = tableau.unique(PATIENT);
        assertThat(finale.id()).isEqualTo(incomplete.id());
        assertThat(finale.statut()).isEqualTo(StatutIntervention.OUVERTE);
        assertThat(finale.referenceExterne()).isEqualTo("AMB-1");
        assertThat(telemetrie.acquittements).containsExactly("A1");
    }

    @Test
    void rienNEstRetenteAvantLeDelaiPrevu() {
        portail.arrete = true;
        traiter("A1", Gravite.CRITIQUE);

        horloge.avancer(Duration.ofMillis(998));
        processus.executer("A1");

        assertThat(portail.appels).isEqualTo(1);
        assertThat(processus.aExecuter()).isEmpty();
    }

    @Test
    void unRefusDefinitifConfieLaFicheAuPersonnel() {
        portail.refuse = true;

        InstanceProcessus p = traiter("A1", Gravite.CRITIQUE);

        assertThat(portail.appels).isEqualTo(1);
        assertThat(tableau.unique(PATIENT).statut()).isEqualTo(StatutIntervention.INCOMPLETE);
        assertThat(telemetrie.acquittements).containsExactly("A1");
        assertThat(p.getStatut()).isEqualTo(StatutProcessus.ACTION_MANUELLE);
        assertThat(p.getDerniereErreur()).isEqualTo("Patient inconnu");
    }

    @Test
    void tableauDeBordEnPanneLAmbulancePartMaisLAlerteAttend() {
        tableau.arrete = true;

        InstanceProcessus p = traiter("A1", Gravite.CRITIQUE);

        assertThat(portail.ambulances).hasSize(1);
        assertThat(telemetrie.acquittements).isEmpty();
        assertThat(p.getEtape()).isEqualTo(Etape.ACTION_REALISEE);
        assertThat(p.getStatut()).isEqualTo(StatutProcessus.EN_ATTENTE);

        tableau.arrete = false;
        attendreEtExecuter("A1", SECONDE);
        assertThat(portail.appels).isEqualTo(1);
        assertThat(tableau.unique(PATIENT).referenceExterne()).isEqualTo("AMB-1");
        assertThat(telemetrie.acquittements).containsExactly("A1");
    }

    @Test
    void tableauDeBordEnPanneUneAlerteRepeteeNeDoublePasLAmbulance() {
        tableau.arrete = true;
        traiter("A1", Gravite.CRITIQUE);
        traiter("A2", Gravite.CRITIQUE);

        assertThat(portail.ambulances).containsOnlyKeys("A1");

        tableau.arrete = false;
        attendreEtExecuter("A1", SECONDE);
        processus.executer("A2");
        assertThat(tableau.unique(PATIENT).alerteId()).isEqualTo("A2");
        assertThat(telemetrie.acquittements).containsExactly("A1", "A2");
    }

    @Test
    void uneAlerteRepeteeMetAJourLaFicheSansNouvelleDemande() {
        traiter("A1", Gravite.CRITIQUE);
        traiter("A2", Gravite.CRITIQUE);

        assertThat(portail.appels).isEqualTo(1);
        Fiche fiche = tableau.unique(PATIENT);
        assertThat(fiche.alerteId()).isEqualTo("A2");
        assertThat(fiche.referenceExterne()).isEqualTo("AMB-1");
        assertThat(telemetrie.acquittements).containsExactly("A1", "A2");
    }

    @Test
    void uneAlerteModereeNeRetrogradePasUneFicheCritique() {
        traiter("A1", Gravite.CRITIQUE);
        traiter("A2", Gravite.MODEREE);

        Fiche fiche = tableau.unique(PATIENT);
        assertThat(fiche.gravite()).isEqualTo(Gravite.CRITIQUE);
        assertThat(fiche.type()).isEqualTo(TypeIntervention.AMBULANCE);
        assertThat(fiche.referenceExterne()).isEqualTo("AMB-1");
        assertThat(portail.rendezVous).isEmpty();
    }

    @Test
    void unePublicationTardiveNeRetrogradePasUneFicheCritique() {
        tableau.arrete = true;
        traiter("A1", Gravite.MODEREE);
        tableau.arrete = false;
        // L'alerte critique est publiée avant la nouvelle tentative de la modérée
        traiter("A2", Gravite.CRITIQUE);

        attendreEtExecuter("A1", SECONDE);

        Fiche fiche = tableau.unique(PATIENT);
        assertThat(fiche.gravite()).isEqualTo(Gravite.CRITIQUE);
        assertThat(fiche.type()).isEqualTo(TypeIntervention.AMBULANCE);
        assertThat(fiche.referenceExterne()).isEqualTo("AMB-1");
        assertThat(telemetrie.acquittements).containsExactly("A2", "A1");
    }

    @Test
    void uneAggravationRequalifieLaFicheEtEnvoieLAmbulance() {
        traiter("A1", Gravite.MODEREE);
        traiter("A2", Gravite.CRITIQUE);

        assertThat(portail.ambulances).containsOnlyKeys("A2");
        Fiche fiche = tableau.unique(PATIENT);
        assertThat(fiche.gravite()).isEqualTo(Gravite.CRITIQUE);
        assertThat(fiche.type()).isEqualTo(TypeIntervention.AMBULANCE);
    }

    @Test
    void uneFicheCritiqueIncompleteEntraineUneSeuleAmbulance() {
        portail.arrete = true;
        traiter("A1", Gravite.CRITIQUE);
        for (int secondes : new int[] {1, 2, 4}) {
            attendreEtExecuter("A1", Duration.ofSeconds(secondes));
        }

        // L'alerte modérée qui suit demande elle aussi une ambulance, toujours en vain
        traiter("A2", Gravite.MODEREE);
        assertThat(tableau.unique(PATIENT).gravite()).isEqualTo(Gravite.CRITIQUE);

        portail.arrete = false;
        attendreEtExecuter("A1", REPRISE);
        processus.executer("A2");

        assertThat(portail.ambulances).containsOnlyKeys("A1");
        assertThat(portail.rendezVous).isEmpty();
        assertThat(tableau.unique(PATIENT).statut()).isEqualTo(StatutIntervention.OUVERTE);
        assertThat(telemetrie.acquittements).containsExactly("A1", "A2");
    }

    @Test
    void uneFicheClotureeParLePersonnelArreteLesTentatives() {
        portail.arrete = true;
        traiter("A1", Gravite.CRITIQUE);
        for (int secondes : new int[] {1, 2, 4}) {
            attendreEtExecuter("A1", Duration.ofSeconds(secondes));
        }
        tableau.cloturer(PATIENT);
        portail.arrete = false;

        attendreEtExecuter("A1", REPRISE);

        assertThat(portail.ambulances).isEmpty();
        assertThat(tableau.unique(PATIENT).statut()).isEqualTo(StatutIntervention.CLOTUREE);
        assertThat(telemetrie.acquittements).containsExactly("A1");
    }

    @Test
    void apresClotureUneNouvelleAlerteOuvreUneNouvelleIntervention() {
        traiter("A1", Gravite.CRITIQUE);
        tableau.cloturer(PATIENT);

        traiter("A2", Gravite.CRITIQUE);

        assertThat(portail.ambulances).containsOnlyKeys("A1", "A2");
        assertThat(tableau.fiches.get(PATIENT)).hasSize(2);
    }

    @Test
    void uneAlerteRejoueeApresTraitementEstSeulementReacquittee() {
        traiter("A1", Gravite.CRITIQUE);
        InstanceProcessus p = traiter("A1", Gravite.CRITIQUE);

        assertThat(portail.appels).isEqualTo(1);
        assertThat(tableau.ecritures).isEqualTo(1);
        assertThat(telemetrie.acquittements).containsExactly("A1", "A1");
        assertThat(p.getStatut()).isEqualTo(StatutProcessus.TERMINE);
    }

    @Test
    void lAcquittementEstRetenteSiLaTelemetrieNeRepondPas() {
        telemetrie.arretee = true;
        InstanceProcessus p = traiter("A1", Gravite.CRITIQUE);
        assertThat(p.getEtape()).isEqualTo(Etape.FICHE_PUBLIEE);

        telemetrie.arretee = false;
        attendreEtExecuter("A1", SECONDE);

        assertThat(telemetrie.acquittements).containsExactly("A1");
        assertThat(tableau.ecritures).isEqualTo(1);
    }

    @Test
    void apresUnRedemarrageLeProcessusReprendOuIlSEtaitArrete() {
        tableau.arrete = true;
        traiter("A1", Gravite.CRITIQUE);

        processus = nouveauProcessus();
        tableau.arrete = false;
        horloge.avancer(SECONDE);
        assertThat(processus.aExecuter()).extracting(InstanceProcessus::getAlerteId)
                .containsExactly("A1");
        processus.executer("A1");

        assertThat(dossier.actes).hasSize(1);
        assertThat(portail.appels).isEqualTo(1);
        assertThat(telemetrie.acquittements).containsExactly("A1");
    }

    private InstanceProcessus traiter(String alerteId, Gravite gravite) {
        processus.recevoir(new AlerteRecue(alerteId, PATIENT, gravite, "Tachycardie"));
        processus.executer(alerteId);
        horloge.avancer(Duration.ofMillis(1));
        return instances.base.get(alerteId);
    }

    private void attendreEtExecuter(String alerteId, Duration attente) {
        horloge.avancer(attente);
        processus.executer(alerteId);
    }
}
