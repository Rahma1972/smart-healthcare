package tn.enicarthage.health.dashboard.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;

/** Donnée propre au tableau de bord : où et comment le patient est suivi. */
@Entity
public class SuiviClinique {
    @Id
    private String patientId;
    @Column(nullable = false)
    private String serviceHospitalier;
    private String pathologie;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NiveauRisque niveauRisque;

    protected SuiviClinique() { }

    public SuiviClinique(String patientId, String serviceHospitalier, String pathologie,
                         NiveauRisque niveauRisque) {
        this.patientId = patientId;
        this.serviceHospitalier = serviceHospitalier;
        this.pathologie = pathologie;
        this.niveauRisque = niveauRisque;
    }

    /** Modèle de recherche : seuls les critères renseignés sont comparés. */
    public static SuiviClinique modele(FiltrePatient filtre) {
        return new SuiviClinique(null, renseigne(filtre.serviceHospitalier()),
                renseigne(filtre.pathologie()), filtre.niveauRisque());
    }

    private static String renseigne(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.trim();
    }

    public String getPatientId() { return patientId; }
    public String getServiceHospitalier() { return serviceHospitalier; }
    public String getPathologie() { return pathologie; }
    public NiveauRisque getNiveauRisque() { return niveauRisque; }
}
