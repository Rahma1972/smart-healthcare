package tn.enicarthage.health.security;

public class JetonIndisponibleException extends RuntimeException {
    public JetonIndisponibleException(Throwable cause) {
        super("Jeton de service indisponible : " + cause.getMessage(), cause);
    }
}
