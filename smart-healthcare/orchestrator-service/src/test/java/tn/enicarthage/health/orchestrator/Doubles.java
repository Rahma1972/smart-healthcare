package tn.enicarthage.health.orchestrator;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import tn.enicarthage.health.orchestrator.client.DossierClient;
import tn.enicarthage.health.orchestrator.client.PortailClient;
import tn.enicarthage.health.orchestrator.client.RefusDefinitifException;
import tn.enicarthage.health.orchestrator.client.ServiceIndisponibleException;
import tn.enicarthage.health.orchestrator.client.TableauDeBordClient;
import tn.enicarthage.health.orchestrator.client.TelemetrieClient;
import tn.enicarthage.health.orchestrator.domain.AlerteRecue;
import tn.enicarthage.health.orchestrator.domain.Couverture;
import tn.enicarthage.health.orchestrator.domain.DemandeFiche;
import tn.enicarthage.health.orchestrator.domain.Fiche;
import tn.enicarthage.health.orchestrator.domain.InstanceProcessus;
import tn.enicarthage.health.orchestrator.domain.StatutIntervention;
import tn.enicarthage.health.orchestrator.domain.StatutProcessus;
import tn.enicarthage.health.orchestrator.repository.InstanceRepository;

/** Remplaçants des quatre services, de la base et de l'horloge pour les tests. */
final class Doubles {

    private Doubles() { }

    static ServiceIndisponibleException panne(String service) {
        return new ServiceIndisponibleException(service, "arrêté pour le test", null);
    }

    static final class HorlogeReglable extends Clock {
        private Instant maintenant = Instant.parse("2026-11-29T08:00:00Z");

        void avancer(Duration duree) {
            maintenant = maintenant.plus(duree);
        }

        @Override
        public Instant instant() {
            return maintenant;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    static final class Instances implements InstanceRepository {
        final Map<String, InstanceProcessus> base = new ConcurrentHashMap<>();

        @Override
        public <S extends InstanceProcessus> S save(S instance) {
            base.put(instance.getAlerteId(), instance);
            return instance;
        }

        @Override
        public Optional<InstanceProcessus> findById(String alerteId) {
            return Optional.ofNullable(base.get(alerteId));
        }

        @Override
        public List<InstanceProcessus>
                findByStatutInAndProchaineTentativeLessThanEqualOrderByRecueLeAsc(
                        Collection<StatutProcessus> statuts, Instant maintenant) {
            return base.values().stream()
                    .filter(i -> statuts.contains(i.getStatut()))
                    .filter(i -> !i.getProchaineTentative().isAfter(maintenant))
                    .sorted(Comparator.comparing(InstanceProcessus::getRecueLe))
                    .toList();
        }

        @Override
        public List<InstanceProcessus> findTop100ByOrderByRecueLeDesc() {
            return base.values().stream()
                    .sorted(Comparator.comparing(InstanceProcessus::getRecueLe).reversed())
                    .limit(100)
                    .toList();
        }

        @Override
        public List<InstanceProcessus> findByPatientIdAndStatutIn(String patientId,
                Collection<StatutProcessus> statuts) {
            return base.values().stream()
                    .filter(i -> i.getPatientId().equals(patientId))
                    .filter(i -> statuts.contains(i.getStatut()))
                    .toList();
        }
    }

    static final class Dossier implements DossierClient {
        final List<String> actes = new ArrayList<>();
        boolean arrete;
        Couverture reponse = Couverture.validee("Droits ouverts (80 %)");

        @Override
        public Couverture verifierCouverture(String patientId, String codeActe, LocalDate date) {
            actes.add(codeActe);
            if (arrete) {
                throw panne("dossier");
            }
            return reponse;
        }
    }

    /** Comme le vrai portail : une seule ressource par alerte. */
    static final class Portail implements PortailClient {
        final Map<String, String> ambulances = new ConcurrentHashMap<>();
        final Map<String, String> rendezVous = new ConcurrentHashMap<>();
        volatile boolean arrete;
        boolean refuse;
        volatile int appels;

        @Override
        public String demanderAmbulance(String patientId, String alerteId, String motif) {
            return creer(ambulances, "AMB-", alerteId);
        }

        @Override
        public String reserverUrgence(String patientId, String alerteId, String motif) {
            return creer(rendezVous, "RDV-", alerteId);
        }

        private String creer(Map<String, String> ressources, String prefixe, String alerteId) {
            appels++;
            if (arrete) {
                throw panne("portail");
            }
            if (refuse) {
                throw new RefusDefinitifException("Patient inconnu", null);
            }
            return ressources.computeIfAbsent(alerteId, a -> prefixe + (ressources.size() + 1));
        }
    }

    /** Comme le vrai tableau de bord : une seule fiche ouverte par patient. */
    static final class Tableau implements TableauDeBordClient {
        final Map<String, List<Fiche>> fiches = new ConcurrentHashMap<>();
        volatile boolean arrete;
        int ecritures;

        @Override
        public synchronized List<Fiche> fiches(String patientId) {
            verifier();
            return List.copyOf(fiches.getOrDefault(patientId, List.of()));
        }

        @Override
        public synchronized Fiche enregistrer(DemandeFiche d) {
            verifier();
            ecritures++;
            List<Fiche> liste =
                    fiches.computeIfAbsent(d.patientId(), p -> new CopyOnWriteArrayList<>());
            Fiche ouverte = liste.stream()
                    .filter(f -> f.statut() != StatutIntervention.CLOTUREE)
                    .findFirst().orElse(null);
            String id = ouverte != null ? ouverte.id()
                    : d.patientId() + "-F" + (liste.size() + 1);
            Fiche fiche = new Fiche(id, d.alerteId(), d.gravite(), d.type(), d.couverture(),
                    d.statut(), d.referenceExterne());
            if (ouverte != null) {
                liste.set(liste.indexOf(ouverte), fiche);
            } else {
                liste.add(fiche);
            }
            return fiche;
        }

        Fiche unique(String patientId) {
            List<Fiche> liste = fiches.get(patientId);
            if (liste == null || liste.size() != 1) {
                throw new AssertionError("Une seule fiche attendue : " + liste);
            }
            return liste.get(0);
        }

        void cloturer(String patientId) {
            Fiche f = unique(patientId);
            fiches.get(patientId).set(0, new Fiche(f.id(), f.alerteId(), f.gravite(), f.type(),
                    f.couverture(), StatutIntervention.CLOTUREE, f.referenceExterne()));
        }

        private void verifier() {
            if (arrete) {
                throw panne("tableau de bord");
            }
        }
    }

    static final class Telemetrie implements TelemetrieClient {
        final List<String> acquittements = new CopyOnWriteArrayList<>();
        final List<Consumer<AlerteRecue>> abonnes = new CopyOnWriteArrayList<>();
        final List<Consumer<Throwable>> erreurs = new CopyOnWriteArrayList<>();
        boolean arretee;

        @Override
        public Runnable abonner(Consumer<AlerteRecue> surAlerte, Consumer<Throwable> surErreur,
                                Runnable surFin) {
            abonnes.add(surAlerte);
            erreurs.add(surErreur);
            return () -> { };
        }

        @Override
        public boolean acquitter(String alerteId) {
            if (arretee) {
                throw panne("télémétrie");
            }
            acquittements.add(alerteId);
            return true;
        }
    }
}
