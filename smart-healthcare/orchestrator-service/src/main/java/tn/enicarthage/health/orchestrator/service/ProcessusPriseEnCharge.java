package tn.enicarthage.health.orchestrator.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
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
import tn.enicarthage.health.orchestrator.domain.Gravite;
import tn.enicarthage.health.orchestrator.domain.InstanceProcessus;
import tn.enicarthage.health.orchestrator.domain.StatutIntervention;
import tn.enicarthage.health.orchestrator.domain.StatutProcessus;
import tn.enicarthage.health.orchestrator.domain.TypeIntervention;
import tn.enicarthage.health.orchestrator.repository.InstanceRepository;

/**
 * Processus métier « prise en charge d'une alerte ». Les activités reprennent le chapitre 2 :
 * réception (receive), invocations (invoke) et choix selon la gravité (switch). Les services
 * ne s'appellent pas entre eux pour agir : seul ce processus les enchaîne.
 *
 * <p>L'état est enregistré après chaque activité. Une activité interrompue peut être rejouée :
 * l'identifiant d'alerte empêche les doublons dans le portail, et le tableau de bord met à
 * jour la fiche ouverte du patient.
 */
@Service
public class ProcessusPriseEnCharge {
    static final String ACTE_CRITIQUE = "URG-DOM";
    static final String ACTE_MODERE = "CONS-URG";

    private static final Logger journal = LoggerFactory.getLogger(ProcessusPriseEnCharge.class);
    private static final Set<StatutProcessus> ACTIFS =
            EnumSet.of(StatutProcessus.EN_COURS, StatutProcessus.EN_ATTENTE);

    private final InstanceRepository instances;
    private final DossierClient dossier;
    private final PortailClient portail;
    private final TableauDeBordClient tableau;
    private final TelemetrieClient telemetrie;
    private final PolitiqueReprise politique;
    private final Clock horloge;

    public ProcessusPriseEnCharge(InstanceRepository instances, DossierClient dossier,
                                  PortailClient portail, TableauDeBordClient tableau,
                                  TelemetrieClient telemetrie, PolitiqueReprise politique,
                                  Clock horloge) {
        this.instances = instances;
        this.dossier = dossier;
        this.portail = portail;
        this.tableau = tableau;
        this.telemetrie = telemetrie;
        this.politique = politique;
        this.horloge = horloge;
    }

    /** Réception : une instance par alerte, même si l'alerte est reçue plusieurs fois. */
    public synchronized InstanceProcessus recevoir(AlerteRecue alerte) {
        Optional<InstanceProcessus> connue = instances.findById(alerte.alerteId());
        if (connue.isEmpty()) {
            journal.info("[{}] Alerte {} reçue, patient {} : {}", alerte.alerteId(),
                    alerte.gravite(), alerte.patientId(), alerte.motif());
            return instances.save(new InstanceProcessus(alerte, horloge.instant()));
        }
        InstanceProcessus instance = connue.get();
        if (instance.estActive()) {
            return instance;
        }
        instance.reprendreAcquittement(horloge.instant());
        return instances.save(instance);
    }

    /** Instances dont une activité est à exécuter maintenant. */
    public List<InstanceProcessus> aExecuter() {
        return instances.findByStatutInAndProchaineTentativeLessThanEqualOrderByRecueLeAsc(
                ACTIFS, horloge.instant());
    }

    /** Enchaîne les activités jusqu'à la fin ou jusqu'à une attente. */
    public void executer(String alerteId) {
        InstanceProcessus instance = instances.findById(alerteId).orElse(null);
        while (instance != null && instance.aExecuter(horloge.instant())) {
            try {
                switch (instance.getEtape()) {
                    case RECUE -> verifierCouverture(instance);
                    case COUVERTURE_VERIFIEE -> intervenir(instance);
                    case ACTION_REALISEE -> publier(instance);
                    case FICHE_PUBLIEE -> acquitter(instance);
                    case ACQUITTEE -> throw new IllegalStateException(
                            "Une instance acquittée n'est plus active");
                }
            } catch (RuntimeException e) {
                differer(instance, e);
            }
            instance = instances.save(instance);
        }
    }

    // ------------------------------------------------- 1. Assurance (SOAP)

    /** L'assurance ne bloque jamais une urgence : en cas de doute, à régulariser. */
    private void verifierCouverture(InstanceProcessus instance) {
        String acte = instance.getGravite() == Gravite.CRITIQUE ? ACTE_CRITIQUE : ACTE_MODERE;
        Couverture couverture;
        try {
            couverture = dossier.verifierCouverture(instance.getPatientId(), acte,
                    LocalDate.now(horloge));
        } catch (RuntimeException e) {
            journal.warn("[{}] {}", instance.getAlerteId(), e.getMessage());
            couverture = Couverture.aRegulariser("Service dossier indisponible");
        }
        instance.couvertureVerifiee(couverture);
        journal.info("[{}] Couverture {} ({}) : {}", instance.getAlerteId(),
                couverture.statut(), acte, couverture.motif());
    }

    // ------------------------------------------------- 2. Choix et action (REST)

    private void intervenir(InstanceProcessus instance) {
        List<Fiche> fiches;
        try {
            fiches = tableau.fiches(instance.getPatientId());
        } catch (ServiceIndisponibleException e) {
            // L'action n'attend pas le tableau de bord
            journal.warn("[{}] {}", instance.getAlerteId(), e.getMessage());
            interventionSansTableau(instance);
            return;
        }
        if (clotureeParLePersonnel(instance, fiches)) {
            journal.info("[{}] Fiche clôturée par le personnel : plus aucune action",
                    instance.getAlerteId());
            instance.clotureeParLePersonnel();
            return;
        }
        Optional<Fiche> ouverte = ouverte(fiches);
        // Une seule intervention ouverte par patient : pas de seconde demande si elle suffit
        if (ouverte.isPresent() && ouverte.get().statut() == StatutIntervention.OUVERTE
                && auMoinsAussiGrave(ouverte.get().gravite(), instance.getGravite())) {
            Fiche fiche = ouverte.get();
            instance.priseEnChargeExistante(fiche.gravite(), fiche.type(), fiche.couverture(),
                    fiche.referenceExterne());
            journal.info("[{}] Patient déjà pris en charge ({} {})", instance.getAlerteId(),
                    fiche.type(), fiche.referenceExterne());
            return;
        }
        // Une fiche critique encore incomplète n'est pas rétrogradée
        Gravite retenue = ouverte.map(Fiche::gravite)
                .filter(g -> auMoinsAussiGrave(g, instance.getGravite()))
                .orElse(instance.getGravite());
        demanderAuPortail(instance, retenue);
    }

    /** Sans accès aux fiches, seules les actions pas encore terminées sont connues. */
    private void interventionSansTableau(InstanceProcessus instance) {
        Optional<InstanceProcessus> existante = instances
                .findByPatientIdAndStatutIn(instance.getPatientId(), ACTIFS).stream()
                .filter(autre -> !autre.getAlerteId().equals(instance.getAlerteId()))
                .filter(autre -> autre.getReferenceExterne() != null)
                .filter(autre -> auMoinsAussiGrave(autre.getGraviteIntervention(),
                        instance.getGravite()))
                .findFirst();
        if (existante.isPresent()) {
            InstanceProcessus autre = existante.get();
            instance.priseEnChargeExistante(autre.getGraviteIntervention(), autre.getType(),
                    autre.getCouverture(), autre.getReferenceExterne());
            journal.info("[{}] Action déjà demandée pour l'alerte {}", instance.getAlerteId(),
                    autre.getAlerteId());
            return;
        }
        demanderAuPortail(instance, instance.getGravite());
    }

    private void demanderAuPortail(InstanceProcessus instance, Gravite retenue) {
        TypeIntervention type = retenue == Gravite.CRITIQUE
                ? TypeIntervention.AMBULANCE : TypeIntervention.RENDEZ_VOUS;
        String motif = "Alerte " + instance.getGravite().name().toLowerCase(Locale.ROOT)
                + " : " + instance.getMotif();
        try {
            String reference = type == TypeIntervention.AMBULANCE
                    ? portail.demanderAmbulance(instance.getPatientId(), instance.getAlerteId(),
                            motif)
                    : portail.reserverUrgence(instance.getPatientId(), instance.getAlerteId(),
                            motif);
            instance.actionRealisee(retenue, type, reference);
            journal.info("[{}] {} obtenu : {}", instance.getAlerteId(), type, reference);
        } catch (RefusDefinitifException e) {
            journal.error("[{}] {}", instance.getAlerteId(), e.getMessage());
            Fiche fiche = publierIncomplete(instance, retenue, type);
            instance.confieeAuPersonnel(fiche.id(), e.getMessage());
        } catch (ServiceIndisponibleException e) {
            differer(instance, e);
            if (politique.essaisRapidesEpuises(instance.getEchecs())
                    && instance.getFicheId() == null) {
                signalerIncomplete(instance, retenue, type);
            }
        }
    }

    /** Le médecin voit l'alerte même si l'action n'a pas encore abouti. */
    private void signalerIncomplete(InstanceProcessus instance, Gravite retenue,
                                    TypeIntervention type) {
        try {
            instance.ficheIncompletePubliee(publierIncomplete(instance, retenue, type).id());
            journal.warn("[{}] Fiche INCOMPLETE publiée", instance.getAlerteId());
        } catch (ServiceIndisponibleException e) {
            // Retentée à la prochaine tentative
            journal.warn("[{}] {}", instance.getAlerteId(), e.getMessage());
        }
    }

    private Fiche publierIncomplete(InstanceProcessus instance, Gravite retenue,
                                    TypeIntervention type) {
        return tableau.enregistrer(new DemandeFiche(instance.getPatientId(),
                instance.getAlerteId(), retenue, type, instance.getCouverture(),
                StatutIntervention.INCOMPLETE, null));
    }

    // ------------------------------------------------- 3. Fiche (GraphQL)

    private void publier(InstanceProcessus instance) {
        String patientId = instance.getPatientId();
        // Le tableau de bord remplace le contenu reçu : ne jamais rétrograder une fiche
        DemandeFiche demande = ouverte(tableau.fiches(patientId))
                .filter(f -> f.gravite().compareTo(instance.getGraviteIntervention()) > 0)
                .map(f -> new DemandeFiche(patientId, instance.getAlerteId(), f.gravite(),
                        f.type(), f.couverture(), f.statut(), f.referenceExterne()))
                .orElseGet(() -> new DemandeFiche(patientId, instance.getAlerteId(),
                        instance.getGraviteIntervention(), instance.getType(),
                        instance.getCouverture(), StatutIntervention.OUVERTE,
                        instance.getReferenceExterne()));
        Fiche fiche = tableau.enregistrer(demande);
        instance.fichePubliee(fiche.id());
        journal.info("[{}] Fiche {} publiée", instance.getAlerteId(), fiche.id());
    }

    // ------------------------------------------------- 4. Acquittement (gRPC)

    private void acquitter(InstanceProcessus instance) {
        if (!telemetrie.acquitter(instance.getAlerteId())) {
            journal.warn("[{}] Alerte inconnue de la télémétrie", instance.getAlerteId());
        }
        instance.acquittee();
        journal.info("[{}] Processus {}", instance.getAlerteId(), instance.getStatut());
    }

    // ------------------------------------------------- Outils

    private void differer(InstanceProcessus instance, RuntimeException cause) {
        Instant quand = horloge.instant()
                .plus(politique.delaiApres(instance.getEchecs() + 1));
        instance.echec(cause.getMessage(), quand);
        if (cause instanceof ServiceIndisponibleException) {
            journal.warn("[{}] {} (nouvelle tentative à {})", instance.getAlerteId(),
                    cause.getMessage(), quand);
        } else {
            journal.error("[{}] Erreur inattendue", instance.getAlerteId(), cause);
        }
    }

    private static boolean clotureeParLePersonnel(InstanceProcessus instance,
                                                  List<Fiche> fiches) {
        return fiches.stream().anyMatch(f -> f.id().equals(instance.getFicheId())
                && f.statut() == StatutIntervention.CLOTUREE);
    }

    private static Optional<Fiche> ouverte(List<Fiche> fiches) {
        return fiches.stream()
                .filter(f -> f.statut() != StatutIntervention.CLOTUREE)
                .findFirst();
    }

    private static boolean auMoinsAussiGrave(Gravite gravite, Gravite reference) {
        return gravite.compareTo(reference) >= 0;
    }
}
