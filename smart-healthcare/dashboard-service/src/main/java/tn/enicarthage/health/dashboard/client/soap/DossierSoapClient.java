package tn.enicarthage.health.dashboard.client.soap;

import java.util.List;
import java.util.Optional;
import tn.enicarthage.health.dashboard.client.DossierClient;
import tn.enicarthage.health.dashboard.client.ServiceIndisponibleException;
import tn.enicarthage.health.dashboard.domain.Acte;
import tn.enicarthage.health.dashboard.domain.DossierPatient;
import tn.enicarthage.health.dashboard.domain.RequeteInvalideException;

/** Appelle le service SOAP à travers son port et traduit les SOAP Fault. */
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
    public Optional<DossierPatient> dossier(String patientId) {
        try {
            DossierXml d = port.consulterDossier(patientId);
            return Optional.of(new DossierPatient(d.nom, d.prenom, d.dateNaissance,
                    d.groupeSanguin, List.copyOf(d.allergies), List.copyOf(d.antecedents)));
        } catch (PatientInconnuFault e) {
            return Optional.empty();
        } catch (RequeteInvalideFault e) {
            throw new RequeteInvalideException(e.getMessage());
        } catch (RuntimeException e) {
            // Connexion refusée, délai dépassé ou Fault non prévue
            throw indisponible(e);
        }
    }

    @Override
    public List<Acte> historique(String patientId, String depuis) {
        try {
            List<ActeXml> actes = port.consulterHistorique(patientId, depuis, null);
            if (actes == null) {
                return List.of();
            }
            return actes.stream().map(a -> new Acte(a.code, a.libelle, a.dateSoin)).toList();
        } catch (PatientInconnuFault e) {
            return List.of();
        } catch (RequeteInvalideFault e) {
            throw new RequeteInvalideException(e.getMessage());
        } catch (RuntimeException e) {
            throw indisponible(e);
        }
    }

    private ServiceIndisponibleException indisponible(RuntimeException cause) {
        apresEchec.run();
        return new ServiceIndisponibleException("dossier", cause);
    }
}
