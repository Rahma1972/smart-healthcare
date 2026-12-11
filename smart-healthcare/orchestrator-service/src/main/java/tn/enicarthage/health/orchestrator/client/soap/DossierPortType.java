package tn.enicarthage.health.orchestrator.client.soap;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import jakarta.xml.bind.annotation.XmlElement;


@WebService(name = "DossierPortType", targetNamespace = DossierPortType.NS)
public interface DossierPortType {
    String NS = "http://healthcare.enicarthage.tn/dossier/v1";

    @WebMethod(operationName = "consulterDossier")
    @WebResult(name = "dossier")
    DossierXml consulterDossier(
            @WebParam(name = "patientId") @XmlElement(required = true) String patientId)
            throws PatientInconnuFault, RequeteInvalideFault;

    @WebMethod(operationName = "verifierDroitsCNAM")
    @WebResult(name = "droits")
    DroitsXml verifierDroitsCNAM(
            @WebParam(name = "patientId") @XmlElement(required = true) String patientId,
            @WebParam(name = "codeActe") @XmlElement(required = true) String codeActe,
            @WebParam(name = "dateSoin") @XmlElement(required = true) String dateSoin)
            throws PatientInconnuFault, RequeteInvalideFault;
}
