package tn.enicarthage.health.orchestrator.client.soap;

import java.time.LocalDate;
import tn.enicarthage.health.orchestrator.client.DossierClient;
import tn.enicarthage.health.orchestrator.client.ServiceIndisponibleException;
import tn.enicarthage.health.orchestrator.domain.Couverture;


public class DossierSoapClient implements DossierClient {
    private final DossierPortType port;
    private final Runnable apresEchec;

    public DossierSoapClient(DossierPortType port) {
        this(port, () -> { });
    }

    public DossierSoapClient(DossierPortType port, Runnable apresEchec) {
        this.port = port;
        this.apresEchec = apresEchec;
    }

    @Override
    public Couverture verifierCouverture(String patientId, String codeActe, LocalDate dateSoin) {
        try {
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
            apresEchec.run();
            throw new ServiceIndisponibleException("dossier", e.getMessage(), e);
        }
    }
}
