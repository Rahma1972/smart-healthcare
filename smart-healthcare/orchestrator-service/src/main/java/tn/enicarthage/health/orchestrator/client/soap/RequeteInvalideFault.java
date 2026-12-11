package tn.enicarthage.health.orchestrator.client.soap;

import jakarta.xml.ws.WebFault;

@WebFault(name = "RequeteInvalideFault", targetNamespace = DossierPortType.NS)
public class RequeteInvalideFault extends Exception {
    private final DetailErreurXml faultInfo;

    public RequeteInvalideFault(String message, DetailErreurXml faultInfo) {
        super(message);
        this.faultInfo = faultInfo;
    }

    public DetailErreurXml getFaultInfo() {
        return faultInfo;
    }
}
