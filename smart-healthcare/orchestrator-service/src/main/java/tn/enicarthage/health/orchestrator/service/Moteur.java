package tn.enicarthage.health.orchestrator.service;

import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Exécute les instances. Les alertes d'un même patient passent par la même file, donc l'une
 * après l'autre ; des patients différents avancent en parallèle. Une surveillance régulière
 * relance les instances en attente, y compris celles restées ouvertes avant un redémarrage.
 */
@Component
public class Moteur {
    private static final Logger journal = LoggerFactory.getLogger(Moteur.class);

    private final ProcessusPriseEnCharge processus;
    private final Duration cadence;
    private final List<ExecutorService> files;
    private final Set<String> enFile = ConcurrentHashMap.newKeySet();
    private final ScheduledExecutorService surveillance =
            Executors.newSingleThreadScheduledExecutor();

    public Moteur(ProcessusPriseEnCharge processus,
                  @Value("${orchestrateur.files}") int nombreFiles,
                  @Value("${orchestrateur.cadence}") Duration cadence) {
        this.processus = processus;
        this.cadence = cadence;
        this.files = IntStream.range(0, nombreFiles)
                .mapToObj(i -> Executors.newSingleThreadExecutor())
                .toList();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void demarrer() {
        surveillance.scheduleWithFixedDelay(this::relancer, 0, cadence.toMillis(),
                TimeUnit.MILLISECONDS);
    }

    /** Sans effet si l'instance attend déjà son tour. */
    public void soumettre(String alerteId, String patientId) {
        if (!enFile.add(alerteId)) {
            return;
        }
        files.get(Math.floorMod(patientId.hashCode(), files.size())).execute(() -> {
            try {
                processus.executer(alerteId);
            } catch (RuntimeException e) {
                // Base inaccessible par exemple : la surveillance relancera l'instance
                journal.error("[{}] Exécution interrompue", alerteId, e);
            } finally {
                enFile.remove(alerteId);
            }
        });
    }

    void relancer() {
        try {
            processus.aExecuter().forEach(i -> soumettre(i.getAlerteId(), i.getPatientId()));
        } catch (RuntimeException e) {
            // Sans ce bloc, une exception arrêterait la surveillance
            journal.error("Lecture des instances impossible", e);
        }
    }

    @PreDestroy
    public void arreter() {
        surveillance.shutdownNow();
        files.forEach(ExecutorService::shutdown);
    }
}
