package tn.enicarthage.health.dashboard.client;

import java.util.function.Consumer;

/** Flux d'éléments auquel on s'abonne ; l'exécution du résultat désabonne. */
@FunctionalInterface
public interface Source<T> {
    Runnable abonner(Consumer<T> surElement, Consumer<Throwable> surErreur, Runnable surFin);
}
