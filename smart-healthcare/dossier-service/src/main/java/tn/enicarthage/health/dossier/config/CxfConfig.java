package tn.enicarthage.health.dossier.config;

import tn.enicarthage.health.dossier.api.DossierWebService;
import tn.enicarthage.health.dossier.securite.ControleRoles;
import jakarta.xml.ws.Endpoint;
import java.util.HashMap;
import java.util.Map;
import org.apache.cxf.Bus;
import org.apache.cxf.jaxws.EndpointImpl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CxfConfig {

    @Bean
    public Endpoint dossierEndpoint(Bus bus, DossierWebService service,
                                    @Value("${app.published-url:}") String publishedUrl) {
        EndpointImpl endpoint = new EndpointImpl(bus, service);
        Map<String, Object> proprietes = new HashMap<>();
        proprietes.put("schema-validation-enabled", "true");
        endpoint.setProperties(proprietes);
        if (!publishedUrl.isBlank()) {
            endpoint.setPublishedEndpointUrl(publishedUrl);
        }
        endpoint.getInInterceptors().add(new ControleRoles());
        endpoint.publish("/dossier");
        return endpoint;
    }
}
