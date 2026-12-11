package tn.enicarthage.health.dashboard.client.soap;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import jakarta.xml.bind.annotation.XmlElement;
import java.util.List;


@WebService(name = "DossierPortType", targetNamespace = DossierPortType.NS)
public interface DossierPortType {
    String NS = "http://healthcare.enicarthage.tn/dossier/v1";

    @WebMethod(operationName = "consulterDossier")
    @WebResult(name = "dossier")
    DossierXml consulterDossier(
            @WebParam(name = "patientId") @XmlElement(required = true) String patientId)
            throws PatientInconnuFault, RequeteInvalideFault;

    @WebMethod(operationName = "consulterHistorique")
    @WebResult(name = "acte")
    List<ActeXml> consulterHistorique(
            @WebParam(name = "patientId") @XmlElement(required = true) String patientId,
            @WebParam(name = "dateDebut") String dateDebut,
            @WebParam(name = "dateFin") String dateFin)
            throws PatientInconnuFault, RequeteInvalideFault;
}
