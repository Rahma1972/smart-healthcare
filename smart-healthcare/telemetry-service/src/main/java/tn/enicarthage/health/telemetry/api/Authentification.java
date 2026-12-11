package tn.enicarthage.health.telemetry.api;

import io.grpc.Context;
import io.grpc.Contexts;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import tn.enicarthage.health.telemetry.TelemetrieServiceGrpc;
import tn.enicarthage.health.telemetry.domain.Capteur;
import tn.enicarthage.health.telemetry.repository.CapteurRepository;
import tn.enicarthage.health.telemetry.service.Empreintes;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Contrôle les métadonnées de chaque appel. Le même port sert deux publics :
 * les capteurs (clé propre à l'appareil) et les services internes (clé de service).
 */
@Component
public class Authentification implements ServerInterceptor {
    public static final Metadata.Key<String> CLE_CAPTEUR =
            Metadata.Key.of("x-cle-capteur", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> CLE_SERVICE =
            Metadata.Key.of("x-cle-service", Metadata.ASCII_STRING_MARSHALLER);

    /** Capteur authentifié, disponible pendant l'appel. */
    static final Context.Key<Capteur> CAPTEUR = Context.key("capteur");

    private static final Set<String> APPELS_DES_CAPTEURS = Set.of(
            TelemetrieServiceGrpc.getEnvoyerConstantesMethod().getFullMethodName(),
            TelemetrieServiceGrpc.getSynchroniserMesuresMethod().getFullMethodName());

    private final CapteurRepository capteurs;
    private final byte[] cleService;

    public Authentification(CapteurRepository capteurs,
                            @Value("${telemetrie.cle-service}") String cleService) {
        this.capteurs = capteurs;
        this.cleService = cleService.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public <Q, R> ServerCall.Listener<Q> interceptCall(ServerCall<Q, R> appel, Metadata entetes,
                                                      ServerCallHandler<Q, R> suite) {
        if (APPELS_DES_CAPTEURS.contains(appel.getMethodDescriptor().getFullMethodName())) {
            Optional<Capteur> capteur = Optional.ofNullable(entetes.get(CLE_CAPTEUR))
                    .flatMap(cle -> capteurs.findByEmpreinteCle(Empreintes.sha256(cle)));
            if (capteur.isEmpty()) {
                return refuser(appel, "Clé de capteur absente ou inconnue (métadonnée x-cle-capteur)");
            }
            Context contexte = Context.current().withValue(CAPTEUR, capteur.get());
            return Contexts.interceptCall(contexte, appel, entetes, suite);
        }
        String cle = entetes.get(CLE_SERVICE);
        if (cle == null
                || !MessageDigest.isEqual(cle.getBytes(StandardCharsets.UTF_8), cleService)) {
            return refuser(appel, "Clé de service absente ou incorrecte (métadonnée x-cle-service)");
        }
        return suite.startCall(appel, entetes);
    }

    private static <Q, R> ServerCall.Listener<Q> refuser(ServerCall<Q, R> appel, String raison) {
        appel.close(Status.UNAUTHENTICATED.withDescription(raison), new Metadata());
        return new ServerCall.Listener<Q>() { };
    }
}
