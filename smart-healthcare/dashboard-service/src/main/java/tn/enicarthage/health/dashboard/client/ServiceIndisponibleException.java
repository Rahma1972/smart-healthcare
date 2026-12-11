package tn.enicarthage.health.dashboard.client;

public class ServiceIndisponibleException extends RuntimeException {
    private final String service;

    public ServiceIndisponibleException(String service, Throwable cause) {
        super("Service " + service + " indisponible", cause);
        this.service = service;
    }

    public String service() {
        return service;
    }
}
