package tn.enicarthage.health.orchestrator.client;

import java.util.function.Consumer;
import tn.enicarthage.health.orchestrator.domain.AlerteRecue;

public interface TelemetrieClient {

    Runnable abonner(Consumer<AlerteRecue> surAlerte, Consumer<Throwable> surErreur,
                     Runnable surFin);

    boolean acquitter(String alerteId);
}
