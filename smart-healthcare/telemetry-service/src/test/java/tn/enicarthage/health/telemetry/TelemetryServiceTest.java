package tn.enicarthage.health.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.protobuf.Timestamp;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.MetadataUtils;
import io.grpc.stub.StreamObserver;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tn.enicarthage.health.telemetry.config.ServeurGrpc;
import tn.enicarthage.health.telemetry.repository.AlerteRepository;
import tn.enicarthage.health.telemetry.repository.MesureRepository;
import tn.enicarthage.health.telemetry.service.SurveillanceService;

/** Tests d'intégration : de vrais appels gRPC sur un serveur démarré sur un port libre. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:test;DB_CLOSE_DELAY=-1",
        "telemetrie.grpc.port=0"})
class TelemetryServiceTest {

    @Autowired
    private ServeurGrpc serveur;
    @Autowired
    private SurveillanceService surveillance;
    @Autowired
    private MesureRepository mesures;
    @Autowired
    private AlerteRepository alertes;

    private ManagedChannel canal;
    /** Donne à chaque mesure un horodatage différent. */
    private final AtomicInteger rang = new AtomicInteger();
    private final Instant depart = Instant.now().truncatedTo(ChronoUnit.MILLIS);

    @BeforeEach
    void preparer() {
        alertes.deleteAll();
        mesures.deleteAll();
        canal = ManagedChannelBuilder.forAddress("localhost", serveur.getPort())
                .usePlaintext().build();
    }

    @AfterEach
    void fermer() throws InterruptedException {
        canal.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
        attendre(() -> surveillance.nombreAbonnesAlertes() == 0
                && surveillance.nombreAbonnesMesures() == 0);
    }

    // ---------------------------------------------------------------- Flux bidirectionnel

    @Test
    void uneMesureNormaleEstAccuseeSansAlerte() throws Exception {
        Constante envoyee = mesure(1, 75, 98, 15);
        Accuse accuse = envoyerEnDirect(1, envoyee);
        assertThat(accuse.getHorodatage()).isEqualTo(envoyee.getHorodatage());
        assertThat(accuse.hasAlerteId()).isFalse();
        assertThat(alertes.count()).isZero();
    }

    @Test
    void uneAnomalieCritiqueArriveAuxAbonnesEnMoinsDeDeuxSecondes() throws Exception {
        Recepteur<Alerte> recepteur = abonner(false);
        attendre(() -> surveillance.nombreAbonnesAlertes() == 1);

        Accuse accuse = envoyerEnDirect(1, mesure(1, 150, 98, 15));

        Alerte alerte = recepteur.recus.poll(2, TimeUnit.SECONDS);
        assertThat(alerte).isNotNull();
        assertThat(alerte.getAlerteId()).isEqualTo(accuse.getAlerteId()).hasSizeLessThanOrEqualTo(64);
        assertThat(alerte.getPatientId()).isEqualTo("PAT-0001");
        assertThat(alerte.getGravite()).isEqualTo(Gravite.CRITIQUE);
        assertThat(alerte.getMesure().getFrequenceCardiaque()).isEqualTo(150);
    }

    @Test
    void uneAnomalieContinueNeProduitQuUneAlerte() throws Exception {
        String premiere = envoyerEnDirect(1, mesure(1, 150, 98, 15)).getAlerteId();
        assertThat(envoyerEnDirect(1, mesure(1, 155, 98, 15)).getAlerteId()).isEqualTo(premiere);
        assertThat(envoyerEnDirect(1, mesure(1, 160, 98, 15)).getAlerteId()).isEqualTo(premiere);
        assertThat(alertes.count()).isEqualTo(1);
    }

    @Test
    void uneAggravationCreeUneNouvelleAlerte() throws Exception {
        String moderee = envoyerEnDirect(1, mesure(1, 120, 98, 15)).getAlerteId();
        String critique = envoyerEnDirect(1, mesure(1, 150, 98, 15)).getAlerteId();
        assertThat(critique).isNotEqualTo(moderee);
        // Une amélioration immédiate reste rattachée à l'alerte critique
        assertThat(envoyerEnDirect(1, mesure(1, 120, 98, 15)).getAlerteId()).isEqualTo(critique);
        assertThat(alertes.count()).isEqualTo(2);
    }

    @Test
    void uneChutePendantUneAlerteCardiaqueEstSignalee() throws Exception {
        String cardiaque = envoyerEnDirect(1, mesure(1, 150, 98, 15)).getAlerteId();
        Constante chute = mesure(1, 80, 98, 15).toBuilder().setChute(true).build();
        assertThat(envoyerEnDirect(1, chute).getAlerteId()).isNotEqualTo(cardiaque);
        // L'anomalie cardiaque reste rattachée à sa propre alerte
        assertThat(envoyerEnDirect(1, mesure(1, 155, 98, 15)).getAlerteId()).isEqualTo(cardiaque);
        assertThat(alertes.count()).isEqualTo(2);
    }

    @Test
    void apresLeDelaiDeSilenceUnNouvelEpisodeEstSignale() throws Exception {
        String premiere = envoyerEnDirect(1, mesure(1, 150, 98, 15)).getAlerteId();
        // Simule deux minutes sans anomalie
        var alerte = alertes.findById(premiere).orElseThrow();
        alerte.signalerAnomalie(Instant.now().minus(2, ChronoUnit.MINUTES));
        alertes.save(alerte);

        assertThat(envoyerEnDirect(1, mesure(1, 150, 98, 15)).getAlerteId()).isNotEqualTo(premiere);
        assertThat(alertes.count()).isEqualTo(2);
    }

    // ---------------------------------------------------------------- Abonnement et acquittement

    @Test
    void lesAlertesNonAcquitteesSontRejouees() throws Exception {
        String id = envoyerEnDirect(1, mesure(1, 150, 98, 15)).getAlerteId();

        // Abonnement après coup : l'alerte est rejouée
        Alerte rejouee = abonner(true).recus.poll(2, TimeUnit.SECONDS);
        assertThat(rejouee).isNotNull();
        assertThat(rejouee.getAlerteId()).isEqualTo(id);

        AcquittementRequest demande = AcquittementRequest.newBuilder().setAlerteId(id).build();
        assertThat(centrale().acquitterAlerte(demande).getAcquittee()).isTrue();
        assertThat(centrale().acquitterAlerte(demande).getAcquittee()).isTrue();

        assertThat(abonner(true).recus.poll(500, TimeUnit.MILLISECONDS)).isNull();
    }

    @Test
    void acquitterUneAlerteInconnueDonneNotFound() {
        assertThat(code(() -> centrale().acquitterAlerte(
                AcquittementRequest.newBuilder().setAlerteId("inconnue").build())))
                .isEqualTo(Status.Code.NOT_FOUND);
    }

    // ---------------------------------------------------------------- Flux client

    @Test
    void laSynchronisationIgnoreLesDoublonsEtNAlertePasSurLePasse() throws Exception {
        Instant passe = depart.minus(1, ChronoUnit.HOURS);
        Constante[] lot = {
                mesure(1, 150, 98, 15, passe),
                mesure(1, 152, 98, 15, passe.plusSeconds(60)),
                mesure(1, 75, 98, 15, passe.plusSeconds(120))};

        for (int envoi = 0; envoi < 2; envoi++) {
            ResumeSynchronisation resume = synchroniser(1, lot);
            assertThat(resume.getMesuresRecues()).isEqualTo(3);
            assertThat(resume.getAnomaliesDetectees()).isEqualTo(2);
        }
        assertThat(mesures.count()).isEqualTo(3);
        assertThat(alertes.count()).isZero();

        // Une anomalie récente, elle, déclenche une alerte
        synchroniser(1, mesure(1, 150, 98, 15));
        assertThat(alertes.count()).isEqualTo(1);
    }

    // ---------------------------------------------------------------- Consultation

    @Test
    void lesDernieresConstantesGardentLesValeursAbsentes() throws Exception {
        PatientRequest patient = PatientRequest.newBuilder().setPatientId("PAT-0001").build();
        assertThat(code(() -> centrale().dernieresConstantes(patient)))
                .isEqualTo(Status.Code.NOT_FOUND);

        envoyerEnDirect(1, mesure(1, 70, 98, 15));
        envoyerEnDirect(1, mesure(1, 80, null, null));

        Constante derniere = centrale().dernieresConstantes(patient);
        assertThat(derniere.getFrequenceCardiaque()).isEqualTo(80);
        assertThat(derniere.hasSpo2()).isFalse();
    }

    @Test
    void lesAlertesRecentesSontFiltreesParPatient() throws Exception {
        envoyerEnDirect(1, mesure(1, 150, 98, 15));
        envoyerEnDirect(2, mesure(2, 150, 98, 15));

        assertThat(centrale().alertesRecentes(AlertesRequest.getDefaultInstance())
                .getAlertesCount()).isEqualTo(2);
        AlertesResponse duDeux = centrale().alertesRecentes(
                AlertesRequest.newBuilder().setPatientId("PAT-0002").setLimite(5).build());
        assertThat(duDeux.getAlertesCount()).isEqualTo(1);
        assertThat(duDeux.getAlertes(0).getPatientId()).isEqualTo("PAT-0002");
    }

    @Test
    void suivreConstantesNeDiffuseQueLePatientDemande() throws Exception {
        Recepteur<Constante> recepteur = new Recepteur<>();
        TelemetrieServiceGrpc.newStub(canal).withInterceptors(cle("x-cle-service", "demo-cle-service"))
                .suivreConstantes(PatientRequest.newBuilder().setPatientId("PAT-0002").build(),
                        recepteur);
        attendre(() -> surveillance.nombreAbonnesMesures() == 1);

        envoyerEnDirect(1, mesure(1, 71, 98, 15));
        envoyerEnDirect(2, mesure(2, 82, 98, 15));

        Constante recue = recepteur.recus.poll(2, TimeUnit.SECONDS);
        assertThat(recue).isNotNull();
        assertThat(recue.getPatientId()).isEqualTo("PAT-0002");
        assertThat(recepteur.recus.poll(300, TimeUnit.MILLISECONDS)).isNull();
    }

    // ---------------------------------------------------------------- Refus

    @Test
    void lesAppelsSansLaBonneCleSontRefuses() throws Exception {
        // Aucune clé
        Recepteur<Accuse> sansCle = new Recepteur<>();
        TelemetrieServiceGrpc.newStub(canal).envoyerConstantes(sansCle);
        assertThat(sansCle.codeDeFin()).isEqualTo(Status.Code.UNAUTHENTICATED);

        // La clé du capteur 1 ne permet pas d'écrire pour le patient 2
        Recepteur<Accuse> usurpation = new Recepteur<>();
        capteur(1).envoyerConstantes(usurpation).onNext(mesure(2, 75, 98, 15));
        assertThat(usurpation.codeDeFin()).isEqualTo(Status.Code.PERMISSION_DENIED);

        // Un capteur ne peut pas lire les alertes
        assertThat(code(() -> TelemetrieServiceGrpc.newBlockingStub(canal)
                .withInterceptors(cle("x-cle-capteur", "demo-cle-capteur-0001"))
                .alertesRecentes(AlertesRequest.getDefaultInstance())))
                .isEqualTo(Status.Code.UNAUTHENTICATED);
        assertThat(mesures.count()).isZero();
    }

    @Test
    void uneValeurImpossibleDonneInvalidArgument() throws Exception {
        Recepteur<Accuse> recepteur = new Recepteur<>();
        capteur(1).envoyerConstantes(recepteur).onNext(mesure(1, 75, 150, 15));
        assertThat(recepteur.codeDeFin()).isEqualTo(Status.Code.INVALID_ARGUMENT);
        assertThat(mesures.count()).isZero();
    }

    // ---------------------------------------------------------------- Outils

    private static io.grpc.ClientInterceptor cle(String nom, String valeur) {
        Metadata entetes = new Metadata();
        entetes.put(Metadata.Key.of(nom, Metadata.ASCII_STRING_MARSHALLER), valeur);
        return MetadataUtils.newAttachHeadersInterceptor(entetes);
    }

    private TelemetrieServiceGrpc.TelemetrieServiceStub capteur(int numero) {
        return TelemetrieServiceGrpc.newStub(canal)
                .withInterceptors(cle("x-cle-capteur", "demo-cle-capteur-000" + numero));
    }

    private TelemetrieServiceGrpc.TelemetrieServiceBlockingStub centrale() {
        return TelemetrieServiceGrpc.newBlockingStub(canal)
                .withInterceptors(cle("x-cle-service", "demo-cle-service"))
                .withDeadlineAfter(5, TimeUnit.SECONDS);
    }

    private Constante mesure(int numero, Integer fc, Integer spo2, Integer fr) {
        return mesure(numero, fc, spo2, fr, depart.plusMillis(rang.incrementAndGet()));
    }

    private Constante mesure(int numero, Integer fc, Integer spo2, Integer fr, Instant instant) {
        Constante.Builder c = Constante.newBuilder()
                .setCapteurId("CAP-000" + numero)
                .setPatientId("PAT-000" + numero)
                .setHorodatage(Timestamp.newBuilder()
                        .setSeconds(instant.getEpochSecond()).setNanos(instant.getNano()));
        if (fc != null) {
            c.setFrequenceCardiaque(fc);
        }
        if (spo2 != null) {
            c.setSpo2(spo2);
        }
        if (fr != null) {
            c.setFrequenceRespiratoire(fr);
        }
        return c.build();
    }

    private Accuse envoyerEnDirect(int numero, Constante constante) throws Exception {
        Recepteur<Accuse> recepteur = new Recepteur<>();
        StreamObserver<Constante> flux = capteur(numero).envoyerConstantes(recepteur);
        flux.onNext(constante);
        Accuse accuse = recepteur.recus.poll(5, TimeUnit.SECONDS);
        flux.onCompleted();
        assertThat(recepteur.codeDeFin()).isEqualTo(Status.Code.OK);
        assertThat(accuse).isNotNull();
        return accuse;
    }

    private ResumeSynchronisation synchroniser(int numero, Constante... lot) throws Exception {
        Recepteur<ResumeSynchronisation> recepteur = new Recepteur<>();
        StreamObserver<Constante> flux = capteur(numero).synchroniserMesures(recepteur);
        for (Constante constante : lot) {
            flux.onNext(constante);
        }
        flux.onCompleted();
        assertThat(recepteur.codeDeFin()).isEqualTo(Status.Code.OK);
        return recepteur.recus.remove();
    }

    private Recepteur<Alerte> abonner(boolean rejouer) {
        Recepteur<Alerte> recepteur = new Recepteur<>();
        TelemetrieServiceGrpc.newStub(canal).withInterceptors(cle("x-cle-service", "demo-cle-service"))
                .sAbonnerAlertes(AbonnementRequest.newBuilder()
                        .setAbonne("test").setRejouerNonAcquittees(rejouer).build(), recepteur);
        return recepteur;
    }

    private static Status.Code code(Runnable appel) {
        try {
            appel.run();
            return Status.Code.OK;
        } catch (StatusRuntimeException e) {
            return e.getStatus().getCode();
        }
    }

    private static void attendre(BooleanSupplier condition) throws InterruptedException {
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condition.getAsBoolean()) {
            assertThat(System.nanoTime()).as("condition atteinte en moins de 5 s").isLessThan(limite);
            Thread.sleep(10);
        }
    }

    /** Collecte les messages d'un flux et son code de fin. */
    private static final class Recepteur<T> implements StreamObserver<T> {
        final BlockingQueue<T> recus = new LinkedBlockingQueue<>();
        private final CompletableFuture<Status.Code> fin = new CompletableFuture<>();

        @Override
        public void onNext(T valeur) {
            recus.add(valeur);
        }

        @Override
        public void onError(Throwable erreur) {
            fin.complete(Status.fromThrowable(erreur).getCode());
        }

        @Override
        public void onCompleted() {
            fin.complete(Status.Code.OK);
        }

        Status.Code codeDeFin() throws Exception {
            return fin.get(5, TimeUnit.SECONDS);
        }
    }
}
