package tn.enicarthage.health.dossier.api.fault;

import jakarta.xml.ws.WebFault;

@WebFault(name = "RequeteInvalideFault", targetNamespace = "http://healthcare.enicarthage.tn/dossier/v1")
public class RequeteInvalideFault extends Exception {
    private final DetailErreur faultInfo;

    public RequeteInvalideFault(String message, DetailErreur faultInfo) {
        super(message);
        this.faultInfo = faultInfo;
    }

    public DetailErreur getFaultInfo() {
        return faultInfo;
    }
}
