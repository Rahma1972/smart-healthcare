package tn.enicarthage.health.sensor;

import com.google.protobuf.Timestamp;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.stub.MetadataUtils;
import io.grpc.stub.StreamObserver;
import tn.enicarthage.health.telemetry.Accuse;
import tn.enicarthage.health.telemetry.Constante;
import tn.enicarthage.health.telemetry.ResumeSynchronisation;
import tn.enicarthage.health.telemetry.TelemetrieServiceGrpc;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Capteur IoT virtuel.
 *
 * <ul>
 *   <li>En direct : flux bidirectionnel EnvoyerConstantes (une mesure, un accusé).</li>
 *   <li>Après une coupure : les mesures non accusées partent par le flux client
 *       SynchroniserMesures, puis le direct reprend.</li>
 * </ul>
 *
 * Options : --serveur, --capteur, --patient, --cle, --scenario
 * (normal, modere, cardiaque, respiratoire, chute, hors-ligne), --intervalle (ms),
 * --nombre (0 = sans fin).
 */
public class CapteurSimulateur {
    private static final int CAPACITE_TAMPON = 1000;

    private final TelemetrieServiceGrpc.TelemetrieServiceStub stub;
    /** Mesures envoyées ou en attente, retirées à la réception de leur accusé. */
    private final Map<Timestamp, Constante> nonAccusees = new LinkedHashMap<>();
    private final AtomicReference<Status> erreurDefinitive = new AtomicReference<>();
    private Direct direct;
    private int accusees;

    CapteurSimulateur(TelemetrieServiceGrpc.TelemetrieServiceStub stub) {
        this.stub = stub;
    }

    public static void main(String[] args) throws InterruptedException {
        Options options = new Options(args, Set.of(
                "serveur", "capteur", "patient", "cle", "scenario", "intervalle", "nombre"));
        String capteur = options.texte("capteur", "CAP-0001");
        // Par défaut, le patient et la clé de démonstration suivent le numéro du capteur
        String numero = capteur.substring(capteur.length() - 4);
        String patient = options.texte("patient", "PAT-" + numero);
        String cle = options.texte("cle", "demo-cle-capteur-" + numero);
        String serveur = options.texte("serveur", "localhost:9090");
        String scenario = options.texte("scenario", "cardiaque");

        // Canal sans chiffrement, comme dans le chapitre 7 (développement uniquement)
        ManagedChannel canal = ManagedChannelBuilder.forTarget(serveur).usePlaintext().build();
        try {
            Metadata entetes = new Metadata();
            entetes.put(Metadata.Key.of("x-cle-capteur", Metadata.ASCII_STRING_MARSHALLER), cle);
            CapteurSimulateur simulateur = new CapteurSimulateur(TelemetrieServiceGrpc.newStub(canal)
                    .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(entetes)));
            System.out.println("Capteur " + capteur + " (" + patient + ") vers " + serveur
                    + ", scénario " + scenario);
            boolean reussi = scenario.equalsIgnoreCase("hors-ligne")
                    ? simulateur.rejouerHorsLigne(capteur, patient)
                    : simulateur.suivre(canal, capteur, patient, Scenario.lire(scenario),
                            options.entier("intervalle", 1000), options.entier("nombre", 30));
            if (!reussi) {
                System.exit(1);
            }
        } finally {
            canal.shutdown().awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    /** Envoie une mesure à chaque intervalle. Renvoie faux si tout n'a pas été accusé. */
    boolean suivre(ManagedChannel canal, String capteur, String patient, Scenario scenario,
                   long intervalle, int nombre) throws InterruptedException {
        Random hasard = new Random();
        for (int n = 0; nombre == 0 || n < nombre; n++) {
            Constante.Builder mesure = nouvelle(capteur, patient, Instant.now());
            scenario.remplir(mesure, n, hasard);
            envoyer(canal, mesure.build());
            Thread.sleep(intervalle);
            if (erreurDefinitive.get() != null) {
                return abandonner();
            }
        }
        // Dernières tentatives pour livrer ce qui reste
        for (int essai = 0; essai < 10 && enAttente() > 0; essai++) {
            if (direct == null || direct.coupe) {
                reconnecter(canal);
            } else {
                Thread.sleep(200);
            }
            if (erreurDefinitive.get() != null) {
                return abandonner();
            }
            Thread.sleep(300);
        }
        if (direct != null && !direct.coupe) {
            try {
                direct.requetes.onCompleted();
                direct.fin.await(5, TimeUnit.SECONDS);
            } catch (IllegalStateException e) {
                // Flux coupé entre-temps
            }
        }
        synchronized (nonAccusees) {
            System.out.println("Terminé : " + accusees + " mesures accusées, "
                    + nonAccusees.size() + " non livrées");
            return nonAccusees.isEmpty();
        }
    }

    private void envoyer(ManagedChannel canal, Constante mesure) throws InterruptedException {
        synchronized (nonAccusees) {
            nonAccusees.put(mesure.getHorodatage(), mesure);
            if (nonAccusees.size() > CAPACITE_TAMPON) {
                nonAccusees.remove(nonAccusees.keySet().iterator().next());
            }
        }
        if (direct == null) {
            direct = ouvrirDirect();
        }
        if (!direct.coupe) {
            System.out.println("-> " + resume(mesure));
            try {
                direct.requetes.onNext(mesure);
            } catch (IllegalStateException e) {
                // Flux coupé entre-temps : la mesure reste dans le tampon
                direct.coupe = true;
            }
        } else {
            System.out.println("Hors ligne, mesure conservée : " + resume(mesure));
            reconnecter(canal);
        }
    }

    /** Envoie le tampon par le flux client ; en cas de succès, rouvre le flux en direct. */
    private void reconnecter(ManagedChannel canal) throws InterruptedException {
        // Demande une nouvelle tentative de connexion sans attendre le délai croissant
        canal.resetConnectBackoff();
        List<Constante> tampon;
        synchronized (nonAccusees) {
            tampon = new ArrayList<>(nonAccusees.values());
        }
        if (!tampon.isEmpty() && synchroniser(tampon)) {
            synchronized (nonAccusees) {
                tampon.forEach(m -> nonAccusees.remove(m.getHorodatage()));
                accusees += tampon.size();
            }
            direct = ouvrirDirect();
        }
    }

    private Direct ouvrirDirect() {
        Direct flux = new Direct();
        // Le stub renvoie l'observateur d'envoi ; celui passé en paramètre reçoit les accusés
        flux.requetes = stub.envoyerConstantes(new StreamObserver<Accuse>() {
            @Override
            public void onNext(Accuse accuse) {
                synchronized (nonAccusees) {
                    if (nonAccusees.remove(accuse.getHorodatage()) != null) {
                        accusees++;
                    }
                }
                if (accuse.hasAlerteId()) {
                    System.out.println("   ! alerte " + accuse.getAlerteId());
                }
            }

            @Override
            public void onError(Throwable erreur) {
                noter(Status.fromThrowable(erreur));
                flux.coupe = true;
                flux.fin.countDown();
            }

            @Override
            public void onCompleted() {
                flux.coupe = true;
                flux.fin.countDown();
            }
        });
        return flux;
    }

    /** Flux client : plusieurs mesures, une seule réponse. */
    boolean synchroniser(List<Constante> mesures) throws InterruptedException {
        CountDownLatch fin = new CountDownLatch(1);
        AtomicReference<ResumeSynchronisation> resume = new AtomicReference<>();
        StreamObserver<Constante> requetes = stub.withDeadlineAfter(10, TimeUnit.SECONDS)
                .synchroniserMesures(new StreamObserver<ResumeSynchronisation>() {
                    @Override
                    public void onNext(ResumeSynchronisation reponse) {
                        resume.set(reponse);
                    }

                    @Override
                    public void onError(Throwable erreur) {
                        noter(Status.fromThrowable(erreur));
                        fin.countDown();
                    }

                    @Override
                    public void onCompleted() {
                        fin.countDown();
                    }
                });
        try {
            for (Constante mesure : mesures) {
                if (fin.getCount() == 0) {
                    break;
                }
                requetes.onNext(mesure);
            }
            if (fin.getCount() > 0) {
                requetes.onCompleted();
            }
        } catch (IllegalStateException e) {
            // Flux déjà fermé : onError a été ou sera appelé
        }
        fin.await(12, TimeUnit.SECONDS);
        ResumeSynchronisation reponse = resume.get();
        if (reponse == null) {
            return false;
        }
        System.out.println("Synchronisation : " + reponse.getMesuresRecues() + " mesures reçues, "
                + reponse.getAnomaliesDetectees() + " anomalies");
        return true;
    }

    /** Scénario « hors-ligne » : mesures de la dernière heure, dont trois anomalies anciennes. */
    private boolean rejouerHorsLigne(String capteur, String patient) throws InterruptedException {
        Random hasard = new Random();
        List<Constante> mesures = new ArrayList<>();
        Instant debut = Instant.now().minus(60, ChronoUnit.MINUTES);
        for (int n = 0; n < 20; n++) {
            Constante.Builder mesure = nouvelle(capteur, patient, debut.plus(n, ChronoUnit.MINUTES));
            Scenario.NORMAL.remplir(mesure, n, hasard);
            if (n >= 10 && n < 13) {
                mesure.setFrequenceCardiaque(145);
            }
            mesures.add(mesure.build());
        }
        boolean reussi = synchroniser(mesures);
        if (!reussi) {
            System.err.println("Échec de la synchronisation : " + erreurDefinitive.get());
        }
        return reussi;
    }

    private void noter(Status statut) {
        System.out.println("Flux interrompu : " + statut.getCode()
                + (statut.getDescription() == null ? "" : " - " + statut.getDescription()));
        // Réessayer ne sert à rien si la requête elle-même est refusée
        switch (statut.getCode()) {
            case UNAUTHENTICATED, PERMISSION_DENIED, INVALID_ARGUMENT, UNIMPLEMENTED ->
                    erreurDefinitive.set(statut);
            default -> { }
        }
    }

    private boolean abandonner() {
        System.err.println("Arrêt : " + erreurDefinitive.get().getCode());
        return false;
    }

    private int enAttente() {
        synchronized (nonAccusees) {
            return nonAccusees.size();
        }
    }

    private static Constante.Builder nouvelle(String capteur, String patient, Instant instant) {
        // Précision à la milliseconde, comme au serveur : l'accusé renvoie le même horodatage
        Instant t = instant.truncatedTo(ChronoUnit.MILLIS);
        return Constante.newBuilder()
                .setCapteurId(capteur)
                .setPatientId(patient)
                .setHorodatage(Timestamp.newBuilder()
                        .setSeconds(t.getEpochSecond()).setNanos(t.getNano()));
    }

    private static String resume(Constante m) {
        return "FC " + m.getFrequenceCardiaque() + "  SpO2 " + m.getSpo2()
                + "  FR " + m.getFrequenceRespiratoire() + (m.getChute() ? "  CHUTE" : "");
    }

    /** État d'un flux en direct. */
    private static final class Direct {
        StreamObserver<Constante> requetes;
        volatile boolean coupe;
        final CountDownLatch fin = new CountDownLatch(1);
    }
}
