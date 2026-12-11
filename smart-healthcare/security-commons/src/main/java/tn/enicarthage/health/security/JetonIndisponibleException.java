package tn.enicarthage.health.security;

/** Aucun jeton utilisable : auth-service est injoignable ou refuse le compte. */
public class JetonIndisponibleException extends RuntimeException {
    public JetonIndisponibleException(Throwable cause) {
        super("Jeton de service indisponible : " + cause.getMessage(), cause);
    }
}
