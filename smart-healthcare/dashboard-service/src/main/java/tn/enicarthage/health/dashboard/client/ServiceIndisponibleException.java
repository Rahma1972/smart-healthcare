package tn.enicarthage.health.dashboard.client;

/** Un des services lus ne répond pas ; seuls les champs concernés restent vides. */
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
