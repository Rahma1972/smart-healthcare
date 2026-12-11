package tn.enicarthage.health.security;

import java.io.IOException;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

/** Ajoute « Authorization: Bearer » aux appels REST et GraphQL d'un service. */
public class JetonHttp implements ClientHttpRequestInterceptor {
    private final JetonService jetons;

    public JetonHttp(JetonService jetons) {
        this.jetons = jetons;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest requete, byte[] corps,
                                        ClientHttpRequestExecution execution) throws IOException {
        try {
            requete.getHeaders().setBearerAuth(jetons.valeur());
        } catch (JetonIndisponibleException e) {
            // Traité par les clients comme un service injoignable : la demande sera rejouée
            throw new IOException(e.getMessage(), e);
        }
        ClientHttpResponse reponse = execution.execute(requete, corps);
        if (reponse.getStatusCode().value() == 401) {
            jetons.renouveler();
        }
        return reponse;
    }
}
