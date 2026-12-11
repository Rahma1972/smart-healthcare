package tn.enicarthage.health.telemetry.api;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;
import tn.enicarthage.health.telemetry.AbonnementRequest;
import tn.enicarthage.health.telemetry.Accuse;
import tn.enicarthage.health.telemetry.AcquittementRequest;
import tn.enicarthage.health.telemetry.AcquittementResponse;
import tn.enicarthage.health.telemetry.Alerte;
import tn.enicarthage.health.telemetry.AlertesRequest;
import tn.enicarthage.health.telemetry.AlertesResponse;
import tn.enicarthage.health.telemetry.Constante;
import tn.enicarthage.health.telemetry.PatientRequest;
import tn.enicarthage.health.telemetry.ResumeSynchronisation;
import tn.enicarthage.health.telemetry.TelemetrieServiceGrpc;
import tn.enicarthage.health.telemetry.domain.Capteur;
import tn.enicarthage.health.telemetry.domain.Mesure;
import tn.enicarthage.health.telemetry.service.Abonne;
import tn.enicarthage.health.telemetry.service.MesureInvalideException;
import tn.enicarthage.health.telemetry.service.SurveillanceService;
import tn.enicarthage.health.telemetry.service.Traitement;
import java.time.Clock;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Implémentation du contrat telemetrie.proto : la classe hérite de la base générée
 * (chapitre 7) et délègue les règles à {@link SurveillanceService}.
 */
@Component
public class TelemetrieGrpc extends TelemetrieServiceGrpc.TelemetrieServiceImplBase {
    private static final Logger journal = LoggerFactory.getLogger(TelemetrieGrpc.class);

    private final SurveillanceService surveillance;
    private final Clock horloge;

    public TelemetrieGrpc(SurveillanceService surveillance, Clock horloge) {
        this.surveillance = surveillance;
        this.horloge = horloge;
    }

    // ---------------------------------------------------------------- Flux bidirectionnel

    @Override
    public StreamObserver<Constante> envoyerConstantes(StreamObserver<Accuse> reponses) {
        Capteur capteur = Authentification.CAPTEUR.get();
        return new FluxEntrant<Accuse>(reponses) {
            @Override
            void traiter(Constante constante) {
                Mesure mesure = mesureAutorisee(constante, capteur);
                Traitement traitement = surveillance.traiterEnDirect(mesure);
                Accuse.Builder accuse = Accuse.newBuilder()
                        .setHorodatage(Conversions.versTimestamp(mesure.getHorodatage()));
                if (traitement.alerteId() != null) {
                    accuse.setAlerteId(traitement.alerteId());
                }
                reponses.onNext(accuse.build());
            }

            @Override
            void terminer() {
                reponses.onCompleted();
            }
        };
    }

    // ---------------------------------------------------------------- Flux client

    @Override
    public StreamObserver<Constante> synchroniserMesures(
            StreamObserver<ResumeSynchronisation> reponse) {
        Capteur capteur = Authentification.CAPTEUR.get();
        return new FluxEntrant<ResumeSynchronisation>(reponse) {
            private int recues;
            private int anomalies;

            @Override
            void traiter(Constante constante) {
                Traitement traitement = surveillance.synchroniser(mesureAutorisee(constante, capteur));
                recues++;
                if (traitement.anormale()) {
                    anomalies++;
                }
            }

            @Override
            void terminer() {
                // Une seule réponse, après la fin du flux du client
                reponse.onNext(ResumeSynchronisation.newBuilder()
                        .setMesuresRecues(recues)
                        .setAnomaliesDetectees(anomalies)
                        .build());
                reponse.onCompleted();
            }
        };
    }

    // ---------------------------------------------------------------- Flux serveur

    @Override
    public void sAbonnerAlertes(AbonnementRequest requete, StreamObserver<Alerte> reponses) {
        if (requete.getAbonne().isBlank()) {
            invalide(reponses, "abonne est obligatoire");
            return;
        }
        journal.info("Abonnement aux alertes : {}", requete.getAbonne());
        AbonneGrpc<tn.enicarthage.health.telemetry.domain.Alerte, Alerte> abonne =
                new AbonneGrpc<>(reponses, Conversions::versMessage, a -> true);
        diffuser(reponses, () -> surveillance.desabonnerAlertes(abonne),
                () -> surveillance.abonnerAlertes(abonne, requete.getRejouerNonAcquittees()));
    }

    @Override
    public void suivreConstantes(PatientRequest requete, StreamObserver<Constante> reponses) {
        String patientId = requete.getPatientId();
        if (patientId.isBlank()) {
            invalide(reponses, "patient_id est obligatoire");
            return;
        }
        AbonneGrpc<Mesure, Constante> abonne = new AbonneGrpc<>(reponses,
                Conversions::versConstante, m -> m.getPatientId().equals(patientId));
        diffuser(reponses, () -> surveillance.desabonnerMesures(abonne),
                () -> surveillance.abonnerMesures(abonne));
    }

    // ---------------------------------------------------------------- Appels unaires

    @Override
    public void acquitterAlerte(AcquittementRequest requete,
                                StreamObserver<AcquittementResponse> reponse) {
        if (!surveillance.acquitter(requete.getAlerteId())) {
            reponse.onError(Status.NOT_FOUND
                    .withDescription("Alerte inconnue : " + requete.getAlerteId())
                    .asRuntimeException());
            return;
        }
        reponse.onNext(AcquittementResponse.newBuilder().setAcquittee(true).build());
        reponse.onCompleted();
    }

    @Override
    public void dernieresConstantes(PatientRequest requete, StreamObserver<Constante> reponse) {
        surveillance.derniereMesure(requete.getPatientId()).ifPresentOrElse(mesure -> {
            reponse.onNext(Conversions.versConstante(mesure));
            reponse.onCompleted();
        }, () -> reponse.onError(Status.NOT_FOUND
                .withDescription("Aucune mesure pour le patient : " + requete.getPatientId())
                .asRuntimeException()));
    }

    @Override
    public void alertesRecentes(AlertesRequest requete, StreamObserver<AlertesResponse> reponse) {
        AlertesResponse.Builder resultat = AlertesResponse.newBuilder();
        surveillance.alertesRecentes(requete.getPatientId(), requete.getLimite())
                .forEach(a -> resultat.addAlertes(Conversions.versMessage(a)));
        reponse.onNext(resultat.build());
        reponse.onCompleted();
    }

    // ---------------------------------------------------------------- Outils

    private Mesure mesureAutorisee(Constante constante, Capteur capteur) {
        Mesure mesure = Conversions.versMesure(constante, horloge);
        // Un capteur ne peut envoyer que ses mesures, pour son patient
        if (!mesure.getCapteurId().equals(capteur.getId())
                || !mesure.getPatientId().equals(capteur.getPatientId())) {
            throw Status.PERMISSION_DENIED
                    .withDescription("La clé ne correspond pas à ce capteur et à ce patient")
                    .asRuntimeException();
        }
        return mesure;
    }

    private static <T> void diffuser(StreamObserver<T> reponses, Runnable desabonner,
                                     Runnable abonner) {
        // Quand le client annule ou se déconnecte, l'abonné est retiré
        ((ServerCallStreamObserver<T>) reponses).setOnCancelHandler(desabonner);
        try {
            abonner.run();
        } catch (RuntimeException e) {
            journal.error("Abonnement impossible", e);
            reponses.onError(Status.INTERNAL.withDescription("Abonnement impossible")
                    .asRuntimeException());
        }
    }

    private static void invalide(StreamObserver<?> reponses, String raison) {
        reponses.onError(Status.INVALID_ARGUMENT.withDescription(raison).asRuntimeException());
    }

    /** Abonné d'un flux serveur : filtre, convertit puis envoie par onNext. */
    private static final class AbonneGrpc<E, M> implements Abonne<E> {
        private final StreamObserver<M> flux;
        private final Function<E, M> conversion;
        private final Predicate<E> filtre;

        AbonneGrpc(StreamObserver<M> flux, Function<E, M> conversion,
                   Predicate<E> filtre) {
            this.flux = flux;
            this.conversion = conversion;
            this.filtre = filtre;
        }

        @Override
        public void recevoir(E element) {
            if (filtre.test(element)) {
                flux.onNext(conversion.apply(element));
            }
        }

        @Override
        public void terminer() {
            flux.onCompleted();
        }
    }

    /**
     * Réception d'un flux de mesures. Les trois callbacks du StreamObserver (chapitre 7) sont
     * gérés ici ; après une erreur, les messages suivants sont ignorés.
     */
    private abstract static class FluxEntrant<R> implements StreamObserver<Constante> {
        private final StreamObserver<R> reponses;
        private boolean ferme;

        FluxEntrant(StreamObserver<R> reponses) {
            this.reponses = reponses;
        }

        abstract void traiter(Constante constante);

        abstract void terminer();

        @Override
        public void onNext(Constante constante) {
            executer(this::traiter, constante);
        }

        @Override
        public void onError(Throwable erreur) {
            ferme = true;
            journal.info("Flux de mesures interrompu : {}", Status.fromThrowable(erreur).getCode());
        }

        @Override
        public void onCompleted() {
            executer(c -> {
                terminer();
                ferme = true;
            }, null);
        }

        private void executer(Consumer<Constante> action, Constante constante) {
            if (ferme) {
                return;
            }
            try {
                action.accept(constante);
            } catch (MesureInvalideException e) {
                echouer(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException());
            } catch (StatusRuntimeException e) {
                echouer(e);
            } catch (RuntimeException e) {
                journal.error("Erreur pendant le traitement d'une mesure", e);
                echouer(Status.INTERNAL.withDescription("Erreur interne").asRuntimeException());
            }
        }

        private void echouer(StatusRuntimeException erreur) {
            ferme = true;
            try {
                reponses.onError(erreur);
            } catch (RuntimeException e) {
                // Appel déjà annulé par le client
            }
        }
    }
}
