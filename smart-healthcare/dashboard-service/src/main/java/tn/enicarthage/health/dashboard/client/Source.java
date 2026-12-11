package tn.enicarthage.health.dashboard.client;

import java.util.function.Consumer;

@FunctionalInterface
public interface Source<T> {
    Runnable abonner(Consumer<T> surElement, Consumer<Throwable> surErreur, Runnable surFin);
}
