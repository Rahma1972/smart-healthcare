package tn.enicarthage.health.dashboard.client;

import io.grpc.Channel;
import io.grpc.ClientInterceptors;
import io.grpc.Context;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.MetadataUtils;
import io.grpc.stub.StreamObserver;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Function;
import tn.enicarthage.health.dashboard.domain.Alerte;
import tn.enicarthage.health.dashboard.domain.Constante;
import tn.enicarthage.health.dashboard.domain.Gravite;
import tn.enicarthage.health.dashboard.domain.RequeteInvalideException;
import tn.enicarthage.health.telemetry.AbonnementRequest;
import tn.enicarthage.health.telemetry.AlertesRequest;
import tn.enicarthage.health.telemetry.PatientRequest;
import tn.enicarthage.health.telemetry.TelemetrieServiceGrpc;

/**
 * Client gRPC de la télémétrie : stub bloquant pour les appels unaires, stub asynchrone
 * pour les flux serveur (chapitre 7).
 */
public class TelemetrieGrpcClient implements TelemetrieClient {
    private static final Metadata.Key<String> CLE_SERVICE =
            Metadata.Key.of("x-cle-service", Metadata.ASCII_STRING_MARSHALLER);

    private final Channel canal;
    private final Duration delai;

    public TelemetrieGrpcClient(Channel canal, String cle, Duration delai) {
        Metadata entetes = new Metadata();
        entetes.put(CLE_SERVICE, cle);
        this.canal = ClientInterceptors.intercept(canal,
                MetadataUtils.newAttachHeadersInterceptor(entetes));
        this.delai = delai;
    }

    @Override
    public Optional<Constante> dernieresConstantes(String patientId) {
        try {
            return Optional.of(convertir(appel().dernieresConstantes(demande(patientId))));
        } catch (StatusRuntimeException e) {
            // NOT_FOUND : aucune mesure reçue pour ce patient, ce n'est pas une panne
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) {
                return Optional.empty();
            }
            throw traduire(e);
        }
    }

    @Override
    public List<Alerte> alertesRecentes(String patientId, int limite) {
        try {
            return appel().alertesRecentes(AlertesRequest.newBuilder()
                            .setPatientId(patientId)
                            .setLimite(limite)
                            .build())
                    .getAlertesList().stream()
                    .map(TelemetrieGrpcClient::convertir)
                    .toList();
        } catch (StatusRuntimeException e) {
            throw traduire(e);
        }
    }

    @Override
    public Source<Alerte> alertes() {
        return flux((TelemetrieServiceGrpc.TelemetrieServiceStub stub,
                     StreamObserver<tn.enicarthage.health.telemetry.Alerte> reception) ->
                        stub.sAbonnerAlertes(AbonnementRequest.newBuilder()
                                .setAbonne("tableau-de-bord-" + UUID.randomUUID())
                                .build(), reception),
                TelemetrieGrpcClient::convertir);
    }

    @Override
    public Source<Constante> constantes(String patientId) {
        return flux((TelemetrieServiceGrpc.TelemetrieServiceStub stub,
                     StreamObserver<tn.enicarthage.health.telemetry.Constante> reception) ->
                        stub.suivreConstantes(demande(patientId), reception),
                TelemetrieGrpcClient::convertir);
    }

    /** Pont entre un flux serveur gRPC et un abonnement annulable. */
    private <M, T> Source<T> flux(
            BiConsumer<TelemetrieServiceGrpc.TelemetrieServiceStub, StreamObserver<M>> ouvrir,
            Function<M, T> conversion) {
        return (surElement, surErreur, surFin) -> {
            // Annuler ce contexte annule l'appel : le serveur retire alors l'abonné
            Context.CancellableContext contexte = Context.ROOT.withCancellation();
            contexte.run(() -> ouvrir.accept(TelemetrieServiceGrpc.newStub(canal),
                    new StreamObserver<M>() {
                        @Override
                        public void onNext(M message) {
                            surElement.accept(conversion.apply(message));
                        }

                        @Override
                        public void onError(Throwable erreur) {
                            if (!contexte.isCancelled()) {
                                surErreur.accept(traduire(erreur));
                            }
                        }

                        @Override
                        public void onCompleted() {
                            surFin.run();
                        }
                    }));
            return () -> contexte.cancel(null);
        };
    }

    /** Chaque appel unaire a sa propre échéance (deadline). */
    private TelemetrieServiceGrpc.TelemetrieServiceBlockingStub appel() {
        return TelemetrieServiceGrpc.newBlockingStub(canal)
                .withDeadlineAfter(delai.toMillis(), TimeUnit.MILLISECONDS);
    }

    private static PatientRequest demande(String patientId) {
        return PatientRequest.newBuilder().setPatientId(patientId).build();
    }

    private static RuntimeException traduire(Throwable erreur) {
        Status statut = Status.fromThrowable(erreur);
        if (statut.getCode() == Status.Code.INVALID_ARGUMENT) {
            return new RequeteInvalideException(statut.getDescription());
        }
        return new ServiceIndisponibleException("télémétrie", erreur);
    }

    private static Constante convertir(tn.enicarthage.health.telemetry.Constante c) {
        return new Constante(c.getPatientId(),
                c.hasFrequenceCardiaque() ? c.getFrequenceCardiaque() : null,
                c.hasSpo2() ? c.getSpo2() : null,
                c.hasFrequenceRespiratoire() ? c.getFrequenceRespiratoire() : null,
                c.getChute(),
                Instant.ofEpochSecond(c.getHorodatage().getSeconds(),
                        c.getHorodatage().getNanos()).toString());
    }

    private static Alerte convertir(tn.enicarthage.health.telemetry.Alerte a) {
        // Une gravité non reconnue est traitée comme critique, par prudence
        Gravite gravite = a.getGravite() == tn.enicarthage.health.telemetry.Gravite.MODEREE
                ? Gravite.MODEREE : Gravite.CRITIQUE;
        return new Alerte(a.getAlerteId(), a.getPatientId(), gravite, a.getMotif(),
                a.hasMesure() ? convertir(a.getMesure()) : null);
    }
}
