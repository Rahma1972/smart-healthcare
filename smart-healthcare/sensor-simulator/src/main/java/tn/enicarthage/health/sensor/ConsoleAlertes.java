package tn.enicarthage.health.sensor;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.stub.MetadataUtils;
import tn.enicarthage.health.telemetry.AbonnementRequest;
import tn.enicarthage.health.telemetry.AcquittementRequest;
import tn.enicarthage.health.telemetry.Alerte;
import tn.enicarthage.health.telemetry.TelemetrieServiceGrpc;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Client de démonstration : affiche les alertes en direct (flux serveur, stub bloquant),
 * en attendant l'orchestrateur. Options : --serveur, --cle-service, --acquitter=true.
 */
public class ConsoleAlertes {
    public static void main(String[] args) throws InterruptedException {
        Options options = new Options(args, Set.of("serveur", "cle-service", "acquitter"));
        String serveur = options.texte("serveur", "localhost:9090");
        boolean acquitter = Boolean.parseBoolean(options.texte("acquitter", "false"));

        ManagedChannel canal = ManagedChannelBuilder.forTarget(serveur).usePlaintext().build();
        try {
            Metadata entetes = new Metadata();
            entetes.put(Metadata.Key.of("x-cle-service", Metadata.ASCII_STRING_MARSHALLER),
                    options.texte("cle-service", "demo-cle-service"));
            TelemetrieServiceGrpc.TelemetrieServiceBlockingStub stub =
                    TelemetrieServiceGrpc.newBlockingStub(canal)
                            .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(entetes));
            System.out.println("En attente d'alertes sur " + serveur + " (Ctrl+C pour arrêter)");
            Iterator<Alerte> alertes = stub.sAbonnerAlertes(AbonnementRequest.newBuilder()
                    .setAbonne("console")
                    .setRejouerNonAcquittees(true)
                    .build());
            while (alertes.hasNext()) {
                Alerte alerte = alertes.next();
                System.out.println("[" + alerte.getGravite() + "] " + alerte.getPatientId() + " : "
                        + alerte.getMotif() + "  (" + alerte.getAlerteId() + ")");
                if (acquitter) {
                    stub.acquitterAlerte(AcquittementRequest.newBuilder()
                            .setAlerteId(alerte.getAlerteId()).build());
                    System.out.println("   acquittée");
                }
            }
            System.out.println("Fin du flux");
        } catch (io.grpc.StatusRuntimeException e) {
            Status statut = e.getStatus();
            System.err.println("Erreur : " + statut.getCode() + " " + statut.getDescription());
            System.exit(1);
        } finally {
            canal.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
        }
    }
}
