package tn.enicarthage.health.dashboard.api;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SubscriptionMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;
import tn.enicarthage.health.dashboard.client.Source;
import tn.enicarthage.health.dashboard.client.TelemetrieClient;
import tn.enicarthage.health.dashboard.domain.Alerte;
import tn.enicarthage.health.dashboard.domain.Constante;
import tn.enicarthage.health.dashboard.domain.Intervention;
import tn.enicarthage.health.dashboard.service.InterventionService;

/** Abonnements temps réel : le client web ne parle jamais gRPC. */
@Controller
public class SubscriptionController {
    private final TelemetrieClient telemetrie;
    private final InterventionService interventions;

    public SubscriptionController(TelemetrieClient telemetrie,
                                  InterventionService interventions) {
        this.telemetrie = telemetrie;
        this.interventions = interventions;
    }

    @PreAuthorize(Acces.SOIGNANT)
    @SubscriptionMapping
    public Flux<Alerte> alerteRecue() {
        return flux(telemetrie.alertes());
    }

    @PreAuthorize(Acces.SOIGNANT)
    @SubscriptionMapping
    public Flux<Constante> constantes(@Argument String patientId) {
        return flux(telemetrie.constantes(patientId));
    }

    @PreAuthorize(Acces.SOIGNANT)
    @SubscriptionMapping
    public Flux<Intervention> interventionMiseAJour() {
        return flux(interventions.misesAJour());
    }

    /** Chaque client abonné ouvre son flux, fermé quand il se désabonne. */
    private static <T> Flux<T> flux(Source<T> source) {
        return Flux.create(emetteur -> {
            Runnable desabonner = source.abonner(emetteur::next, emetteur::error,
                    emetteur::complete);
            emetteur.onDispose(desabonner::run);
        });
    }
}
