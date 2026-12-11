package tn.enicarthage.health.orchestrator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import tn.enicarthage.health.orchestrator.client.ServiceIndisponibleException;
import tn.enicarthage.health.orchestrator.client.soap.DetailErreurXml;
import tn.enicarthage.health.orchestrator.client.soap.DossierPortType;
import tn.enicarthage.health.orchestrator.client.soap.DossierSoapClient;
import tn.enicarthage.health.orchestrator.client.soap.DossierXml;
import tn.enicarthage.health.orchestrator.client.soap.DroitsXml;
import tn.enicarthage.health.orchestrator.client.soap.PatientInconnuFault;
import tn.enicarthage.health.orchestrator.domain.Couverture;
import tn.enicarthage.health.orchestrator.domain.StatutCouverture;

/** Traduction des réponses SOAP en couverture, avec un faux port. */
class DossierSoapClientTest {
    private static final LocalDate DATE = LocalDate.of(2026, 11, 29);

    private final DroitsXml droits = new DroitsXml();
    private Exception erreur;
    private String dateRecue;

    private final DossierSoapClient client = new DossierSoapClient(new DossierPortType() {
        @Override
        public DossierXml consulterDossier(String patientId) throws PatientInconnuFault {
            if (erreur instanceof PatientInconnuFault inconnu) {
                throw inconnu;
            }
            if (erreur instanceof RuntimeException transport) {
                throw transport;
            }
            return new DossierXml();
        }

        @Override
        public DroitsXml verifierDroitsCNAM(String patientId, String codeActe, String date) {
            dateRecue = date;
            return droits;
        }
    });

    @Test
    void desDroitsOuvertsValidentLaCouverture() {
        droits.droitsValides = true;
        droits.tauxRemboursement = 80;
        droits.motif = "Droits ouverts";

        Couverture c = client.verifierCouverture("PAT-0001", "URG-DOM", DATE);

        assertThat(c).isEqualTo(Couverture.validee("Droits ouverts (80 %)"));
        assertThat(dateRecue).isEqualTo("2026-11-29");
    }

    @Test
    void desDroitsFermesSontARegulariser() {
        droits.motif = "Aucune couverture active";

        assertThat(client.verifierCouverture("PAT-0004", "URG-DOM", DATE).statut())
                .isEqualTo(StatutCouverture.A_REGULARISER);
    }

    @Test
    void uneSoapFaultEstUneReponseEtNonUnePanne() {
        erreur = new PatientInconnuFault("Patient inconnu", new DetailErreurXml());

        assertThat(client.verifierCouverture("PAT-9999", "URG-DOM", DATE))
                .isEqualTo(Couverture.aRegulariser("Patient inconnu"));
    }

    @Test
    void uneErreurDeTransportEstUnePanne() {
        erreur = new IllegalStateException("connexion refusée");

        assertThatThrownBy(() -> client.verifierCouverture("PAT-0001", "URG-DOM", DATE))
                .isInstanceOf(ServiceIndisponibleException.class);
    }
}
