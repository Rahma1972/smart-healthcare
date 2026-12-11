package tn.enicarthage.health.orchestrator.client;

import io.grpc.Channel;
import io.grpc.ClientInterceptors;
import io.grpc.Context;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.MetadataUtils;
import io.grpc.stub.StreamObserver;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import tn.enicarthage.health.orchestrator.domain.AlerteRecue;
import tn.enicarthage.health.orchestrator.domain.Gravite;
import tn.enicarthage.health.telemetry.AbonnementRequest;
import tn.enicarthage.health.telemetry.AcquittementRequest;
import tn.enicarthage.health.telemetry.Alerte;
import tn.enicarthage.health.telemetry.TelemetrieServiceGrpc;

/** Flux serveur SAbonnerAlertes et appel unaire AcquitterAlerte (chapitre 7). */
public class TelemetrieGrpcClient implements TelemetrieClient {
    static final String NOM_ABONNE = "orchestrateur";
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
    public Runnable abonner(Consumer<AlerteRecue> surAlerte, Consumer<Throwable> surErreur,
                            Runnable surFin) {
        AbonnementRequest demande = AbonnementRequest.newBuilder()
                .setAbonne(NOM_ABONNE)
                .setRejouerNonAcquittees(true)
                .build();
        // Annuler ce contexte annule l'appel : le serveur retire alors l'abonné
        Context.CancellableContext contexte = Context.ROOT.withCancellation();
        contexte.run(() -> TelemetrieServiceGrpc.newStub(canal).sAbonnerAlertes(demande,
                new StreamObserver<Alerte>() {
                    @Override
                    public void onNext(Alerte message) {
                        surAlerte.accept(convertir(message));
                    }

                    @Override
                    public void onError(Throwable erreur) {
                        if (!contexte.isCancelled()) {
                            surErreur.accept(erreur);
                        }
                    }

                    @Override
                    public void onCompleted() {
                        surFin.run();
                    }
                }));
        return () -> contexte.cancel(null);
    }

    @Override
    public boolean acquitter(String alerteId) {
        try {
            TelemetrieServiceGrpc.newBlockingStub(canal)
                    .withDeadlineAfter(delai.toMillis(), TimeUnit.MILLISECONDS)
                    .acquitterAlerte(AcquittementRequest.newBuilder()
                            .setAlerteId(alerteId)
                            .build());
            return true;
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) {
                return false;
            }
            throw new ServiceIndisponibleException("télémétrie",
                    e.getStatus().getCode().name(), e);
        }
    }

    private static AlerteRecue convertir(Alerte a) {
        // Une gravité non reconnue est traitée comme critique, par prudence
        Gravite gravite = a.getGravite() == tn.enicarthage.health.telemetry.Gravite.MODEREE
                ? Gravite.MODEREE : Gravite.CRITIQUE;
        return new AlerteRecue(a.getAlerteId(), a.getPatientId(), gravite, a.getMotif());
    }
}
