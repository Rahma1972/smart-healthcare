package tn.enicarthage.health.telemetry.config;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.ServerInterceptors;
import tn.enicarthage.health.telemetry.api.Authentification;
import tn.enicarthage.health.telemetry.api.TelemetrieGrpc;
import tn.enicarthage.health.telemetry.service.SurveillanceService;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

/** Démarre et arrête le serveur gRPC avec l'application (ServerBuilder, chapitre 7). */
@Component
public class ServeurGrpc implements SmartLifecycle {
    private static final Logger journal = LoggerFactory.getLogger(ServeurGrpc.class);

    private final TelemetrieGrpc service;
    private final Authentification authentification;
    private final SurveillanceService surveillance;
    private final int port;
    private Server serveur;

    public ServeurGrpc(TelemetrieGrpc service, Authentification authentification,
            SurveillanceService surveillance, @Value("${telemetrie.grpc.port}") int port) {
        this.service = service;
        this.authentification = authentification;
        this.surveillance = surveillance;
        this.port = port;
    }

    @Override
    public void start() {
        try {
            serveur = ServerBuilder.forPort(port)
                    .addService(ServerInterceptors.intercept(service, authentification))
                    .build()
                    .start();
            journal.info("Serveur gRPC démarré sur le port {}", serveur.getPort());
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible d'ouvrir le port gRPC " + port, e);
        }
    }

    @Override
    public void stop() {
        if (serveur == null) {
            return;
        }
        surveillance.fermerFlux();
        serveur.shutdown();
        try {
            if (!serveur.awaitTermination(5, TimeUnit.SECONDS)) {
                serveur.shutdownNow();
            }
        } catch (InterruptedException e) {
            serveur.shutdownNow();
            Thread.currentThread().interrupt();
        }
        serveur = null;
    }

    @Override
    public boolean isRunning() {
        return serveur != null;
    }

    /** Port réellement ouvert (utile quand le port configuré vaut 0, dans les tests). */
    public int getPort() {
        return serveur.getPort();
    }
}
