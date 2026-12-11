package tn.enicarthage.health.dashboard.service;

import java.util.Optional;
import tn.enicarthage.health.dashboard.domain.Coordonnees;
import tn.enicarthage.health.dashboard.domain.DossierPatient;
import tn.enicarthage.health.dashboard.domain.NiveauRisque;
import tn.enicarthage.health.dashboard.domain.SuiviClinique;

/**
 * Un patient pendant une requête GraphQL (type Patient du schéma). Les données locales sont
 * immédiates ; celles des autres services ne sont lues que si la requête les demande.
 */
public class FichePatient {
    private final SuiviClinique suivi;
    private final Memo<Optional<DossierPatient>> dossier;
    private final Memo<Optional<Coordonnees>> coordonnees;

    FichePatient(SuiviClinique suivi, Memo<Optional<DossierPatient>> dossier,
                 Memo<Optional<Coordonnees>> coordonnees) {
        this.suivi = suivi;
        this.dossier = dossier;
        this.coordonnees = coordonnees;
    }

    public String getId() { return suivi.getPatientId(); }
    public String getServiceHospitalier() { return suivi.getServiceHospitalier(); }
    public String getPathologie() { return suivi.getPathologie(); }
    public NiveauRisque getNiveauRisque() { return suivi.getNiveauRisque(); }

    public Optional<DossierPatient> dossier() { return dossier.get(); }
    public Optional<Coordonnees> coordonnees() { return coordonnees.get(); }
}
