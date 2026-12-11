package tn.enicarthage.health.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.google.protobuf.Timestamp;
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
import tn.enicarthage.health.dashboard.client.ServiceIndisponibleException;
import tn.enicarthage.health.dashboard.client.TelemetrieGrpcClient;
import tn.enicarthage.health.dashboard.domain.Alerte;
import tn.enicarthage.health.dashboard.domain.Constante;
import tn.enicarthage.health.dashboard.domain.Gravite;
import tn.enicarthage.health.telemetry.AbonnementRequest;
import tn.enicarthage.health.telemetry.AlertesRequest;
import tn.enicarthage.health.telemetry.AlertesResponse;
import tn.enicarthage.health.telemetry.PatientRequest;
import tn.enicarthage.health.telemetry.TelemetrieServiceGrpc;

/** Le client gRPC face à un faux serveur de télémétrie : de vrais appels, sans Spring. */
class TelemetrieGrpcClientTest {
    private static final Duration DELAI = Duration.ofSeconds(5);

    private final BlockingQueue<String> clesRecues = new LinkedBlockingQueue<>();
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
                clesRecues.add(String.valueOf(entetes.get(Metadata.Key.of("x-cle-service",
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
        client = new TelemetrieGrpcClient(canal, "cle-de-test", DELAI);
    }

    @AfterEach
    void arreter() throws InterruptedException {
        canal.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
        serveur.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
    }

    @Test
    void laCleDeServiceAccompagneLAppelEtUneMesureAbsenteResteNulle() throws Exception {
        Constante c = client.dernieresConstantes("PAT-0001").orElseThrow();

        assertThat(clesRecues.poll(5, TimeUnit.SECONDS)).isEqualTo("cle-de-test");
        assertThat(c.frequenceCardiaque()).isEqualTo(150);
        assertThat(c.spo2()).isNull();
        assertThat(c.horodatage()).isEqualTo("1970-01-01T00:01:00Z");
    }

    @Test
    void aucuneMesureDonneUnResultatVide() {
        assertThat(client.dernieresConstantes("PAT-SANS-MESURE")).isEmpty();
    }

    @Test
    void lesAlertesRecentesSontConverties() {
        assertThat(client.alertesRecentes("PAT-0001", 3)).singleElement().satisfies(a -> {
            assertThat(a.gravite()).isEqualTo(Gravite.CRITIQUE);
            assertThat(a.motif()).isEqualTo("limite 3");
            assertThat(a.mesure()).isNull();
        });
    }

    @Test
    void lAbonnementRecoitLesAlertesPuisSAnnuleCoteServeur() throws Exception {
        BlockingQueue<Alerte> recues = new LinkedBlockingQueue<>();
        Runnable desabonner = client.alertes().abonner(recues::add, e -> { }, () -> { });

        Alerte alerte = recues.poll(5, TimeUnit.SECONDS);
        assertThat(alerte).isNotNull();
        assertThat(alerte.id()).isEqualTo("A1");

        desabonner.run();
        assertThat(annulation.await(5, TimeUnit.SECONDS)).isTrue();
    }

    @Test
    void unFluxInterrompuEstSignaleCommeUnePanne() throws Exception {
        CompletableFuture<Throwable> erreur = new CompletableFuture<>();
        client.constantes("PAT-0001").abonner(c -> { }, erreur::complete, () -> { });

        assertThat(erreur.get(5, TimeUnit.SECONDS))
                .isInstanceOf(ServiceIndisponibleException.class);
    }

    @Test
    void unServeurArreteDonneServiceIndisponible() throws Exception {
        serveur.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);

        assertThatThrownBy(() -> client.alertesRecentes("PAT-0001", 5))
                .isInstanceOf(ServiceIndisponibleException.class)
                .hasMessage("Service télémétrie indisponible");
    }

    private class FausseTelemetrie extends TelemetrieServiceGrpc.TelemetrieServiceImplBase {

        @Override
        public void dernieresConstantes(PatientRequest requete,
                StreamObserver<tn.enicarthage.health.telemetry.Constante> reponse) {
            if (!requete.getPatientId().equals("PAT-0001")) {
                reponse.onError(Status.NOT_FOUND.asRuntimeException());
                return;
            }
            reponse.onNext(tn.enicarthage.health.telemetry.Constante.newBuilder()
                    .setPatientId("PAT-0001")
                    .setFrequenceCardiaque(150)
                    .setHorodatage(Timestamp.newBuilder().setSeconds(60))
                    .build());
            reponse.onCompleted();
        }

        @Override
        public void alertesRecentes(AlertesRequest requete,
                StreamObserver<AlertesResponse> reponse) {
            reponse.onNext(AlertesResponse.newBuilder()
                    .addAlertes(alerte("limite " + requete.getLimite()))
                    .build());
            reponse.onCompleted();
        }

        @Override
        public void sAbonnerAlertes(AbonnementRequest requete,
                StreamObserver<tn.enicarthage.health.telemetry.Alerte> reponses) {
            ((ServerCallStreamObserver<?>) reponses).setOnCancelHandler(annulation::countDown);
            reponses.onNext(alerte("Tachycardie"));
        }

        @Override
        public void suivreConstantes(PatientRequest requete,
                StreamObserver<tn.enicarthage.health.telemetry.Constante> reponses) {
            reponses.onError(Status.UNAVAILABLE.asRuntimeException());
        }

        private tn.enicarthage.health.telemetry.Alerte alerte(String motif) {
            return tn.enicarthage.health.telemetry.Alerte.newBuilder()
                    .setAlerteId("A1")
                    .setPatientId("PAT-0001")
                    .setGravite(tn.enicarthage.health.telemetry.Gravite.CRITIQUE)
                    .setMotif(motif)
                    .build();
        }
    }
}
