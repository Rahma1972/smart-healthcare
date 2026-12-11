package tn.enicarthage.health.orchestrator.client;

public class ServiceIndisponibleException extends RuntimeException {

    public ServiceIndisponibleException(String service, String detail, Throwable cause) {
        super("Service " + service + " indisponible : " + detail, cause);
    }
}
