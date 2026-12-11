package tn.enicarthage.health.orchestrator.client.soap;

import jakarta.xml.ws.WebFault;

@WebFault(name = "PatientInconnuFault", targetNamespace = DossierPortType.NS)
public class PatientInconnuFault extends Exception {
    private final DetailErreurXml faultInfo;

    public PatientInconnuFault(String message, DetailErreurXml faultInfo) {
        super(message);
        this.faultInfo = faultInfo;
    }

    public DetailErreurXml getFaultInfo() {
        return faultInfo;
    }
}
