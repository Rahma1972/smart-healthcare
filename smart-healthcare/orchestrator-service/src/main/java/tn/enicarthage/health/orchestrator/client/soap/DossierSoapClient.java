package tn.enicarthage.health.orchestrator.client.soap;

import java.time.LocalDate;
import tn.enicarthage.health.orchestrator.client.DossierClient;
import tn.enicarthage.health.orchestrator.client.ServiceIndisponibleException;
import tn.enicarthage.health.orchestrator.domain.Couverture;

/**
 * Appelle le service SOAP à travers son port. Une SOAP Fault est une réponse : la couverture
 * est alors à régulariser. Une erreur de transport est une panne.
 */
public class DossierSoapClient implements DossierClient {
    private final DossierPortType port;
    private final Runnable apresEchec;

    public DossierSoapClient(DossierPortType port) {
        this(port, () -> { });
    }

    /** @param apresEchec exécuté après un échec technique (par exemple renouveler le jeton) */
    public DossierSoapClient(DossierPortType port, Runnable apresEchec) {
        this.port = port;
        this.apresEchec = apresEchec;
    }

    @Override
    public Couverture verifierCouverture(String patientId, String codeActe, LocalDate dateSoin) {
        try {
            // Le dossier certifié confirme d'abord que le patient est connu
            port.consulterDossier(patientId);
            DroitsXml droits = port.verifierDroitsCNAM(patientId, codeActe, dateSoin.toString());
            if (!droits.droitsValides) {
                return Couverture.aRegulariser(droits.motif);
            }
            String taux = droits.tauxRemboursement == null
                    ? "" : " (" + droits.tauxRemboursement + " %)";
            return Couverture.validee(droits.motif + taux);
        } catch (PatientInconnuFault | RequeteInvalideFault e) {
            return Couverture.aRegulariser(e.getMessage());
        } catch (RuntimeException e) {
            // Connexion refusée, délai dépassé ou Fault non prévue
            apresEchec.run();
            throw new ServiceIndisponibleException("dossier", e.getMessage(), e);
        }
    }
}
