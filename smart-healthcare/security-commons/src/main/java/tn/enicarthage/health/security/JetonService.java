package tn.enicarthage.health.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.function.Supplier;

/**
 * Jeton de rôle SERVICE d'un microservice : obtenu à la première utilisation, gardé en
 * mémoire, renouvelé avant son expiration.
 *
 * <p>Si auth-service ne répond pas au moment du renouvellement, l'ancien jeton reste utilisé
 * tant qu'il n'a pas expiré : une panne de l'authentification n'arrête pas aussitôt le
 * processus d'urgence.
 */
public class JetonService {

    /** Jeton reçu d'auth-service et date à partir de laquelle il n'est plus valable. */
    public record Jeton(String valeur, Instant expiration) { }

    private final Supplier<Jeton> connexion;
    private final Clock horloge;
    private final Duration marge;
    private Jeton courant;
    private boolean aRenouveler;

    /**
     * @param connexion demande un nouveau jeton ; lève une exception en cas d'échec
     * @param marge     avance prise sur l'expiration pour renouveler
     */
    public JetonService(Supplier<Jeton> connexion, Clock horloge, Duration marge) {
        this.connexion = connexion;
        this.horloge = horloge;
        this.marge = marge;
    }

    /** @throws JetonIndisponibleException s'il n'y a ni nouveau jeton ni ancien encore valable */
    public synchronized String valeur() {
        Instant maintenant = horloge.instant();
        boolean perime = courant == null || aRenouveler
                || !maintenant.isBefore(courant.expiration().minus(marge));
        if (perime) {
            try {
                courant = connexion.get();
                aRenouveler = false;
            } catch (RuntimeException e) {
                if (courant == null || !maintenant.isBefore(courant.expiration())) {
                    throw new JetonIndisponibleException(e);
                }
            }
        }
        return courant.valeur();
    }

    /**
     * Après un refus ou une panne : un nouveau jeton sera demandé au prochain appel (par
     * exemple si auth-service a redémarré avec une nouvelle clé de signature).
     */
    public synchronized void renouveler() {
        aRenouveler = true;
    }
}
