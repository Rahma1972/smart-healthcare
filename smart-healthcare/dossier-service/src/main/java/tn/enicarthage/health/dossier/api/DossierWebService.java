package tn.enicarthage.health.dossier.api;

import tn.enicarthage.health.dossier.api.dto.ActeCertifieDto;
import tn.enicarthage.health.dossier.api.dto.ActeSaisiDto;
import tn.enicarthage.health.dossier.api.dto.ComparaisonDto;
import tn.enicarthage.health.dossier.api.dto.DossierPatientDto;
import tn.enicarthage.health.dossier.api.dto.DroitsDto;
import tn.enicarthage.health.dossier.api.dto.FeuilleDeSoinsDto;
import tn.enicarthage.health.dossier.api.fault.DetailErreur;
import tn.enicarthage.health.dossier.api.fault.PatientInconnuFault;
import tn.enicarthage.health.dossier.api.fault.RequeteInvalideFault;
import tn.enicarthage.health.dossier.domain.PriseEnCharge;
import tn.enicarthage.health.dossier.service.ActeSaisi;
import tn.enicarthage.health.dossier.service.DossierMetier;
import tn.enicarthage.health.dossier.service.PatientInconnuException;
import tn.enicarthage.health.dossier.service.RequeteInvalideException;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import jakarta.xml.bind.annotation.XmlElement;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/** Service SOAP. Le WSDL est généré à partir de ces annotations (approche bottom-up). */
@Component
@WebService(serviceName = "DossierService", portName = "DossierPort", name = "DossierPortType",
        targetNamespace = DossierWebService.NS)
public class DossierWebService {
    public static final String NS = "http://healthcare.enicarthage.tn/dossier/v1";

    private final DossierMetier metier;

    public DossierWebService(DossierMetier metier) {
        this.metier = metier;
    }

    @WebMethod(operationName = "consulterDossier")
    @WebResult(name = "dossier")
    public DossierPatientDto consulterDossier(
            @WebParam(name = "patientId") @XmlElement(required = true) String patientId)
            throws PatientInconnuFault, RequeteInvalideFault {
        return executer(() -> DossierPatientDto.de(metier.consulterDossier(patientId)));
    }

    @WebMethod(operationName = "verifierDroitsCNAM")
    @WebResult(name = "droits")
    public DroitsDto verifierDroitsCNAM(
            @WebParam(name = "patientId") @XmlElement(required = true) String patientId,
            @WebParam(name = "codeActe") @XmlElement(required = true) String codeActe,
            @WebParam(name = "dateSoin") @XmlElement(required = true)
            String dateSoin)
            throws PatientInconnuFault, RequeteInvalideFault {
        return executer(() -> DroitsDto.de(metier.verifierDroits(patientId, codeActe, date(dateSoin))));
    }

    @WebMethod(operationName = "emettreFeuilleDeSoins")
    @WebResult(name = "feuille")
    public FeuilleDeSoinsDto emettreFeuilleDeSoins(
            @WebParam(name = "patientId") @XmlElement(required = true) String patientId,
            @WebParam(name = "medecinId") @XmlElement(required = true) String medecinId,
            @WebParam(name = "dateSoin") @XmlElement(required = true)
            String dateSoin,
            @WebParam(name = "acte") @XmlElement(required = true) List<ActeSaisiDto> actes)
            throws PatientInconnuFault, RequeteInvalideFault {
        return executer(() -> {
            List<ActeSaisi> saisis = actes == null
                    ? List.of() : actes.stream().map(ActeSaisiDto::versMetier).toList();
            return FeuilleDeSoinsDto.de(
                    metier.emettreFeuille(patientId, medecinId, date(dateSoin), saisis));
        });
    }

    @WebMethod(operationName = "consulterHistorique")
    @WebResult(name = "acte")
    public List<ActeCertifieDto> consulterHistorique(
            @WebParam(name = "patientId") @XmlElement(required = true) String patientId,
            @WebParam(name = "dateDebut")
            String dateDebut,
            @WebParam(name = "dateFin")
            String dateFin)
            throws PatientInconnuFault, RequeteInvalideFault {
        return executer(() -> metier.consulterHistorique(patientId, date(dateDebut), date(dateFin))
                .stream().map(ActeCertifieDto::de).toList());
    }

    @WebMethod(operationName = "comparerGaranties")
    @WebResult(name = "comparaison")
    public ComparaisonDto comparerGaranties(
            @WebParam(name = "patientId") @XmlElement(required = true) String patientId,
            @WebParam(name = "codeActe") @XmlElement(required = true) String codeActe,
            @WebParam(name = "priseEnChargeA") @XmlElement(required = true) PriseEnCharge a,
            @WebParam(name = "priseEnChargeB") @XmlElement(required = true) PriseEnCharge b)
            throws PatientInconnuFault, RequeteInvalideFault {
        return executer(() -> ComparaisonDto.de(
                metier.comparerGaranties(patientId, codeActe, a, b)));
    }

    /** Dates échangées au format AAAA-MM-JJ ; une valeur vide signifie « non renseignée ». */
    private static LocalDate date(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(valeur.trim());
        } catch (DateTimeParseException e) {
            throw new RequeteInvalideException("Date attendue au format AAAA-MM-JJ : " + valeur);
        }
    }

    /** Traduit les erreurs métier en SOAP Fault. */
    private static <T> T executer(Supplier<T> action)
            throws PatientInconnuFault, RequeteInvalideFault {
        try {
            return action.get();
        } catch (PatientInconnuException e) {
            throw new PatientInconnuFault(e.getMessage(),
                    new DetailErreur("PATIENT_INCONNU", e.getMessage()));
        } catch (RequeteInvalideException e) {
            throw new RequeteInvalideFault(e.getMessage(),
                    new DetailErreur("REQUETE_INVALIDE", e.getMessage()));
        }
    }
}
