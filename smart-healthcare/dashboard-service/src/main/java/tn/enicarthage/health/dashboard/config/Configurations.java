package tn.enicarthage.health.dashboard.config;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import java.time.Clock;
import java.time.Duration;
import org.apache.cxf.frontend.ClientProxy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tn.enicarthage.health.dashboard.client.DossierClient;
import tn.enicarthage.health.dashboard.client.PortailClient;
import tn.enicarthage.health.dashboard.client.PortailRestClient;
import tn.enicarthage.health.dashboard.client.TelemetrieClient;
import tn.enicarthage.health.dashboard.client.TelemetrieGrpcClient;
import tn.enicarthage.health.dashboard.client.soap.DossierPortType;
import tn.enicarthage.health.dashboard.client.soap.DossierSoapClient;
import tn.enicarthage.health.dashboard.client.soap.PortDossier;
import tn.enicarthage.health.security.ConnexionService;
import tn.enicarthage.health.security.JetonHttp;
import tn.enicarthage.health.security.JetonService;
import tn.enicarthage.health.security.JetonSoap;

/** Un client par service lu, chacun avec ses délais. */
@Configuration
public class Configurations {

    @Bean
    Clock horloge() {
        return Clock.systemDefaultZone();
    }

    /** Jeton de rôle SERVICE, demandé au premier appel et renouvelé avant expiration. */
    @Bean
    JetonService jetonService(RestClient.Builder constructeur,
                              @Value("${services.auth.url}") String url,
                              @Value("${services.auth.identifiant}") String identifiant,
                              @Value("${services.auth.secret}") String secret,
                              @Value("${services.delai-connexion}") Duration connexion,
                              @Value("${services.delai-reponse}") Duration reponse,
                              Clock horloge) {
        RestClient auth = constructeur.baseUrl(url)
                .requestFactory(transport(connexion, reponse)).build();
        return new JetonService(new ConnexionService(auth, identifiant, secret, horloge),
                horloge, Duration.ofMinutes(5));
    }

    @Bean
    DossierClient dossierClient(@Value("${services.dossier.url}") String url,
                                @Value("${services.delai-connexion}") Duration connexion,
                                @Value("${services.delai-reponse}") Duration reponse,
                                JetonService jetons) {
        DossierPortType port = PortDossier.creer(url, connexion, reponse);
        ClientProxy.getClient(port).getOutInterceptors().add(new JetonSoap(jetons));
        return new DossierSoapClient(port, jetons::renouveler);
    }

    @Bean
    PortailClient portailClient(RestClient.Builder constructeur,
                                @Value("${services.portail.url}") String url,
                                @Value("${services.delai-connexion}") Duration connexion,
                                @Value("${services.delai-reponse}") Duration reponse,
                                JetonService jetons) {
        return new PortailRestClient(constructeur.baseUrl(url)
                .requestFactory(transport(connexion, reponse))
                .requestInterceptor(new JetonHttp(jetons))
                .build());
    }

    /** Un seul canal, partagé par tous les appels ; il se connecte au premier besoin. */
    @Bean(destroyMethod = "shutdownNow")
    ManagedChannel canalTelemetrie(@Value("${services.telemetrie.adresse}") String adresse) {
        return ManagedChannelBuilder.forTarget(adresse).usePlaintext().build();
    }

    @Bean
    TelemetrieClient telemetrieClient(ManagedChannel canalTelemetrie,
                                      @Value("${services.telemetrie.cle}") String cle,
                                      @Value("${services.delai-reponse}") Duration reponse) {
        return new TelemetrieGrpcClient(canalTelemetrie, cle, reponse);
    }

    private static SimpleClientHttpRequestFactory transport(Duration connexion,
                                                            Duration reponse) {
        SimpleClientHttpRequestFactory transport = new SimpleClientHttpRequestFactory();
        transport.setConnectTimeout(connexion);
        transport.setReadTimeout(reponse);
        return transport;
    }
}
