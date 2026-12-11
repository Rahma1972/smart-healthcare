package tn.enicarthage.health.dossier.api.fault;

import jakarta.xml.ws.WebFault;

@WebFault(name = "PatientInconnuFault", targetNamespace = "http://healthcare.enicarthage.tn/dossier/v1")
public class PatientInconnuFault extends Exception {
    private final DetailErreur faultInfo;

    public PatientInconnuFault(String message, DetailErreur faultInfo) {
        super(message);
        this.faultInfo = faultInfo;
    }

    public DetailErreur getFaultInfo() {
        return faultInfo;
    }
}
