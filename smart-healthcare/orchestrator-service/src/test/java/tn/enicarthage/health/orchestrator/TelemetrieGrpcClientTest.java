package tn.enicarthage.health.orchestrator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.ServerInterceptors;
import io.grpc.Status;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;
import java.time.Duration;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.enicarthage.health.orchestrator.client.ServiceIndisponibleException;
import tn.enicarthage.health.orchestrator.client.TelemetrieGrpcClient;
import tn.enicarthage.health.orchestrator.domain.AlerteRecue;
import tn.enicarthage.health.orchestrator.domain.Gravite;
import tn.enicarthage.health.telemetry.AbonnementRequest;
import tn.enicarthage.health.telemetry.AcquittementRequest;
import tn.enicarthage.health.telemetry.AcquittementResponse;
import tn.enicarthage.health.telemetry.Alerte;
import tn.enicarthage.health.telemetry.TelemetrieServiceGrpc;

/** Le client gRPC face à un faux serveur de télémétrie : de vrais appels, sans Spring. */
class TelemetrieGrpcClientTest {
    private final BlockingQueue<String> cles = new LinkedBlockingQueue<>();
    private final BlockingQueue<AbonnementRequest> demandes = new LinkedBlockingQueue<>();
    private final CountDownLatch annulation = new CountDownLatch(1);
    private Server serveur;
    private ManagedChannel canal;
    private TelemetrieGrpcClient client;

    @BeforeEach
    void demarrer() throws Exception {
        ServerInterceptor releveCle = new ServerInterceptor() {
            @Override
            public <Q, R> ServerCall.Listener<Q> interceptCall(ServerCall<Q, R> appel,
                    Metadata entetes, ServerCallHandler<Q, R> suite) {
                cles.add(String.valueOf(entetes.get(Metadata.Key.of("x-cle-service",
                        Metadata.ASCII_STRING_MARSHALLER))));
                return suite.startCall(appel, entetes);
            }
        };
        serveur = ServerBuilder.forPort(0)
                .addService(ServerInterceptors.intercept(new FausseTelemetrie(), releveCle))
                .build()
                .start();
        canal = ManagedChannelBuilder.forAddress("localhost", serveur.getPort())
                .usePlaintext().build();
        client = new TelemetrieGrpcClient(canal, "cle-de-test", Duration.ofSeconds(5));
    }

    @AfterEach
    void arreter() throws InterruptedException {
        canal.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
        serveur.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
    }

    @Test
    void lAbonnementDemandeLeRejeuEtRecoitLesAlertes() throws Exception {
        BlockingQueue<AlerteRecue> recues = new LinkedBlockingQueue<>();

        Runnable annuler = client.abonner(recues::add, e -> { }, () -> { });

        assertThat(recues.poll(5, TimeUnit.SECONDS))
                .isEqualTo(new AlerteRecue("A1", "PAT-0001", Gravite.MODEREE, "Tachycardie"));
        // Gravité inconnue : traitée comme critique
        assertThat(recues.poll(5, TimeUnit.SECONDS).gravite()).isEqualTo(Gravite.CRITIQUE);
        AbonnementRequest demande = demandes.poll(5, TimeUnit.SECONDS);
        assertThat(demande.getRejouerNonAcquittees()).isTrue();
        assertThat(demande.getAbonne()).isEqualTo("orchestrateur");
        assertThat(cles.poll(5, TimeUnit.SECONDS)).isEqualTo("cle-de-test");

        annuler.run();
        assertThat(annulation.await(5, TimeUnit.SECONDS)).isTrue();
    }

    @Test
    void lAcquittementDistingueUneAlerteInconnue() {
        assertThat(client.acquitter("A1")).isTrue();
        assertThat(client.acquitter("INCONNUE")).isFalse();
    }

    @Test
    void unServeurArreteSignaleUnePanne() throws Exception {
        serveur.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);

        assertThatThrownBy(() -> client.acquitter("A1"))
                .isInstanceOf(ServiceIndisponibleException.class);
        CompletableFuture<Throwable> erreur = new CompletableFuture<>();
        client.abonner(a -> { }, erreur::complete, () -> { });
        assertThat(erreur.get(5, TimeUnit.SECONDS)).isNotNull();
    }

    private class FausseTelemetrie extends TelemetrieServiceGrpc.TelemetrieServiceImplBase {

        @Override
        public void sAbonnerAlertes(AbonnementRequest requete,
                StreamObserver<Alerte> reponses) {
            demandes.add(requete);
            ((ServerCallStreamObserver<?>) reponses).setOnCancelHandler(annulation::countDown);
            reponses.onNext(alerte("A1")
                    .setGravite(tn.enicarthage.health.telemetry.Gravite.MODEREE)
                    .build());
            reponses.onNext(alerte("A2").build());
        }

        @Override
        public void acquitterAlerte(AcquittementRequest requete,
                StreamObserver<AcquittementResponse> reponse) {
            if (!requete.getAlerteId().equals("A1")) {
                reponse.onError(Status.NOT_FOUND.asRuntimeException());
                return;
            }
            reponse.onNext(AcquittementResponse.newBuilder().setAcquittee(true).build());
            reponse.onCompleted();
        }

        private Alerte.Builder alerte(String id) {
            return Alerte.newBuilder().setAlerteId(id).setPatientId("PAT-0001")
                    .setMotif("Tachycardie");
        }
    }
}
