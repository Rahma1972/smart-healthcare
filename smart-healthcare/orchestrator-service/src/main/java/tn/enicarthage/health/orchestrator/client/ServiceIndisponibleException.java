package tn.enicarthage.health.orchestrator.client;

/** Panne passagère : l'activité sera retentée. */
public class ServiceIndisponibleException extends RuntimeException {

    public ServiceIndisponibleException(String service, String detail, Throwable cause) {
        super("Service " + service + " indisponible : " + detail, cause);
    }
}
