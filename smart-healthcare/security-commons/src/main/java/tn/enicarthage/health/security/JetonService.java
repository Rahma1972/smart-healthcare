package tn.enicarthage.health.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.function.Supplier;


public class JetonService {

    public record Jeton(String valeur, Instant expiration) { }

    private final Supplier<Jeton> connexion;
    private final Clock horloge;
    private final Duration marge;
    private Jeton courant;
    private boolean aRenouveler;


    public JetonService(Supplier<Jeton> connexion, Clock horloge, Duration marge) {
        this.connexion = connexion;
        this.horloge = horloge;
        this.marge = marge;
    }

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


    public synchronized void renouveler() {
        aRenouveler = true;
    }
}
