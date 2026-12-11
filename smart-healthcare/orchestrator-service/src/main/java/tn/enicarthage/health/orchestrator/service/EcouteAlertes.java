package tn.enicarthage.health.orchestrator.service;

import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import tn.enicarthage.health.orchestrator.client.TelemetrieClient;
import tn.enicarthage.health.orchestrator.domain.AlerteRecue;
import tn.enicarthage.health.orchestrator.domain.InstanceProcessus;

/**
 * Activité de réception : maintient l'abonnement au flux d'alertes. Après une coupure, le
 * nouvel abonnement rejoue les alertes non acquittées : aucune n'est perdue.
 */
@Component
public class EcouteAlertes {
    private static final Logger journal = LoggerFactory.getLogger(EcouteAlertes.class);

    private final TelemetrieClient telemetrie;
    private final ProcessusPriseEnCharge processus;
    private final Moteur moteur;
    private final Duration delaiReconnexion;
    private final ScheduledExecutorService reconnexions =
            Executors.newSingleThreadScheduledExecutor();

    private Runnable annulation;
    private boolean reconnexionPrevue;
    private boolean arretee;

    public EcouteAlertes(TelemetrieClient telemetrie, ProcessusPriseEnCharge processus,
                         Moteur moteur,
                         @Value("${orchestrateur.delai-reconnexion}") Duration delaiReconnexion) {
        this.telemetrie = telemetrie;
        this.processus = processus;
        this.moteur = moteur;
        this.delaiReconnexion = delaiReconnexion;
    }

    @EventListener(ApplicationReadyEvent.class)
    public synchronized void demarrer() {
        if (arretee) {
            return;
        }
        reconnexionPrevue = false;
        journal.info("Abonnement aux alertes de la télémétrie");
        annulation = telemetrie.abonner(this::recevoir,
                erreur -> reconnecter(erreur.getMessage()),
                () -> reconnecter("flux terminé par le serveur"));
    }

    private void recevoir(AlerteRecue alerte) {
        try {
            InstanceProcessus instance = processus.recevoir(alerte);
            moteur.soumettre(instance.getAlerteId(), instance.getPatientId());
        } catch (RuntimeException e) {
            // Alerte non enregistrée : un nouvel abonnement la fera rejouer
            journal.error("[{}] Réception impossible", alerte.alerteId(), e);
            reconnecter("alerte à rejouer");
        }
    }

    private synchronized void reconnecter(String raison) {
        if (arretee || reconnexionPrevue) {
            return;
        }
        reconnexionPrevue = true;
        journal.warn("Abonnement interrompu ({}), reprise dans {} s", raison,
                delaiReconnexion.toSeconds());
        if (annulation != null) {
            annulation.run();
        }
        reconnexions.schedule(this::demarrer, delaiReconnexion.toMillis(),
                TimeUnit.MILLISECONDS);
    }

    @PreDestroy
    public synchronized void arreter() {
        arretee = true;
        reconnexions.shutdownNow();
        if (annulation != null) {
            annulation.run();
        }
    }
}
