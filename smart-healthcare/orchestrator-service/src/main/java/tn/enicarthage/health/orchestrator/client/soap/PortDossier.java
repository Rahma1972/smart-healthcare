package tn.enicarthage.health.orchestrator.client.soap;

import java.time.Duration;
import org.apache.cxf.frontend.ClientProxy;
import org.apache.cxf.jaxws.JaxWsProxyFactoryBean;
import org.apache.cxf.transport.http.HTTPConduit;
import org.apache.cxf.transports.http.configuration.HTTPClientPolicy;

public final class PortDossier {

    private PortDossier() { }

    public static DossierPortType creer(String adresse, Duration connexion, Duration reponse) {
        JaxWsProxyFactoryBean fabrique = new JaxWsProxyFactoryBean();
        fabrique.setServiceClass(DossierPortType.class);
        fabrique.setAddress(adresse);
        DossierPortType port = (DossierPortType) fabrique.create();

        HTTPClientPolicy delais = new HTTPClientPolicy();
        delais.setConnectionTimeout(connexion.toMillis());
        delais.setReceiveTimeout(reponse.toMillis());
        HTTPConduit transport = (HTTPConduit) ClientProxy.getClient(port).getConduit();
        transport.setClient(delais);
        return port;
    }
}
