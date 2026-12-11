package tn.enicarthage.health.dashboard.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.ExampleMatcher;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import tn.enicarthage.health.dashboard.client.DossierClient;
import tn.enicarthage.health.dashboard.client.PortailClient;
import tn.enicarthage.health.dashboard.client.TelemetrieClient;
import tn.enicarthage.health.dashboard.domain.Acte;
import tn.enicarthage.health.dashboard.domain.Alerte;
import tn.enicarthage.health.dashboard.domain.Constante;
import tn.enicarthage.health.dashboard.domain.FiltrePatient;
import tn.enicarthage.health.dashboard.domain.Prescription;
import tn.enicarthage.health.dashboard.domain.RequeteInvalideException;
import tn.enicarthage.health.dashboard.domain.SuiviClinique;
import tn.enicarthage.health.dashboard.repository.SuiviCliniqueRepository;

/** Consultation : composition des données locales et de celles des trois autres services. */
@Service
public class PatientService {
    private static final int LIMITE_MAXIMALE = 100;

    private final SuiviCliniqueRepository suivis;
    private final DossierClient dossiers;
    private final PortailClient portail;
    private final TelemetrieClient telemetrie;
    private final Clock horloge;

    public PatientService(SuiviCliniqueRepository suivis, DossierClient dossiers,
                          PortailClient portail, TelemetrieClient telemetrie, Clock horloge) {
        this.suivis = suivis;
        this.dossiers = dossiers;
        this.portail = portail;
        this.telemetrie = telemetrie;
        this.horloge = horloge;
    }

    public Optional<FichePatient> trouver(String patientId) {
        return suivis.findById(patientId).map(this::fiche);
    }

    /** Filtrage dynamique sans tenir compte de la casse. */
    public List<FichePatient> filtrer(FiltrePatient filtre) {
        FiltrePatient criteres = filtre == null ? new FiltrePatient(null, null, null) : filtre;
        Example<SuiviClinique> exemple = Example.of(SuiviClinique.modele(criteres),
                ExampleMatcher.matching().withIgnoreCase());
        return suivis.findAll(exemple, Sort.by("patientId")).stream().map(this::fiche).toList();
    }

    public Optional<Constante> dernieresConstantes(String patientId) {
        return telemetrie.dernieresConstantes(patientId);
    }

    public List<Alerte> alertesRecentes(String patientId, int limite) {
        verifier(limite);
        return telemetrie.alertesRecentes(patientId, limite);
    }

    /** Prescriptions sans date de fin, ou dont la fin n'est pas dépassée. */
    public List<Prescription> traitementEnCours(String patientId) {
        LocalDate aujourdhui = LocalDate.now(horloge);
        return portail.prescriptions(patientId).stream()
                .filter(p -> p.dateFin() == null || !p.dateFin().isBefore(aujourdhui))
                .toList();
    }

    /** Actes certifiés, du plus récent au plus ancien. */
    public List<Acte> historique(String patientId, String depuis, int limite) {
        verifier(limite);
        return dossiers.historique(patientId, depuis).stream()
                .sorted(Comparator.comparing(Acte::date).reversed())
                .limit(limite)
                .toList();
    }

    private FichePatient fiche(SuiviClinique suivi) {
        String id = suivi.getPatientId();
        return new FichePatient(suivi,
                new Memo<>(() -> dossiers.dossier(id)),
                new Memo<>(() -> portail.coordonnees(id)));
    }

    private static void verifier(int limite) {
        if (limite < 1 || limite > LIMITE_MAXIMALE) {
            throw new RequeteInvalideException(
                    "limite doit être comprise entre 1 et " + LIMITE_MAXIMALE);
        }
    }
}
