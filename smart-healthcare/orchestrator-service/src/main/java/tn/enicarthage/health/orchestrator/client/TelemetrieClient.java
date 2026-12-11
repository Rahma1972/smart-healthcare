package tn.enicarthage.health.orchestrator.client;

import java.util.function.Consumer;
import tn.enicarthage.health.orchestrator.domain.AlerteRecue;

public interface TelemetrieClient {

    /**
     * S'abonne aux alertes, en commençant par celles qui ne sont pas acquittées.
     *
     * @return une action qui annule l'abonnement
     */
    Runnable abonner(Consumer<AlerteRecue> surAlerte, Consumer<Throwable> surErreur,
                     Runnable surFin);

    /** Renvoie faux si la télémétrie ne connaît pas cette alerte. */
    boolean acquitter(String alerteId);
}
