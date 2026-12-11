package tn.enicarthage.health.dashboard.service;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import tn.enicarthage.health.dashboard.client.Source;

public class Diffuseur<T> implements Source<T> {
    private final List<Consumer<T>> abonnes = new CopyOnWriteArrayList<>();

    @Override
    public Runnable abonner(Consumer<T> surElement, Consumer<Throwable> surErreur,
                            Runnable surFin) {
        Consumer<T> abonne = surElement::accept;
        abonnes.add(abonne);
        return () -> abonnes.remove(abonne);
    }

    public void publier(T element) {
        for (Consumer<T> abonne : abonnes) {
            try {
                abonne.accept(element);
            } catch (RuntimeException e) {
                abonnes.remove(abonne);
            }
        }
    }

    public int nombreAbonnes() {
        return abonnes.size();
    }
}
