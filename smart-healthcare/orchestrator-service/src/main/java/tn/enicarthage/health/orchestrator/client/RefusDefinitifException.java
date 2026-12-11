package tn.enicarthage.health.orchestrator.client;

/** La demande est incorrecte : la renvoyer telle quelle ne servirait à rien. */
public class RefusDefinitifException extends RuntimeException {

    public RefusDefinitifException(String message, Throwable cause) {
        super(message, cause);
    }
}
