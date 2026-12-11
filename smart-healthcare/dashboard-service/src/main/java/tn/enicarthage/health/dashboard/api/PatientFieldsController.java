package tn.enicarthage.health.dashboard.api;

import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import tn.enicarthage.health.dashboard.domain.Acte;
import tn.enicarthage.health.dashboard.domain.Alerte;
import tn.enicarthage.health.dashboard.domain.Constante;
import tn.enicarthage.health.dashboard.domain.Coordonnees;
import tn.enicarthage.health.dashboard.domain.DossierPatient;
import tn.enicarthage.health.dashboard.domain.Prescription;
import tn.enicarthage.health.dashboard.service.FichePatient;
import tn.enicarthage.health.dashboard.service.PatientService;

/**
 * Resolvers des champs de Patient lus dans un autre service (chapitre 6 : un resolver par
 * champ). Chacun n'est exécuté que si le champ figure dans la requête.
 */
@Controller
@SchemaMapping(typeName = "Patient")
public class PatientFieldsController {
    private final PatientService patients;

    public PatientFieldsController(PatientService patients) {
        this.patients = patients;
    }

    // ------------------------------------------------ Dossier certifié (SOAP)

    @PreAuthorize(Acces.IDENTITE)
    @SchemaMapping
    public String nom(FichePatient p) {
        return p.dossier().map(DossierPatient::nom).orElse(null);
    }

    @PreAuthorize(Acces.IDENTITE)
    @SchemaMapping
    public String prenom(FichePatient p) {
        return p.dossier().map(DossierPatient::prenom).orElse(null);
    }

    @PreAuthorize(Acces.MEDECIN)
    @SchemaMapping
    public String dateNaissance(FichePatient p) {
        return p.dossier().map(DossierPatient::dateNaissance).orElse(null);
    }

    @PreAuthorize(Acces.MEDECIN)
    @SchemaMapping
    public String groupeSanguin(FichePatient p) {
        return p.dossier().map(DossierPatient::groupeSanguin).orElse(null);
    }

    @PreAuthorize(Acces.MEDECIN)
    @SchemaMapping
    public List<String> allergies(FichePatient p) {
        return p.dossier().map(DossierPatient::allergies).orElse(null);
    }

    @PreAuthorize(Acces.MEDECIN)
    @SchemaMapping
    public List<String> antecedents(FichePatient p) {
        return p.dossier().map(DossierPatient::antecedents).orElse(null);
    }

    @PreAuthorize(Acces.MEDECIN)
    @SchemaMapping
    public List<Acte> historiqueSoins(FichePatient p, @Argument String depuis,
                                      @Argument Integer limite) {
        return patients.historique(p.getId(), depuis, limite == null ? 10 : limite);
    }

    // ------------------------------------------------ Portail patient (REST)

    @PreAuthorize(Acces.MEDECIN)
    @SchemaMapping
    public String telephone(FichePatient p) {
        return p.coordonnees().map(Coordonnees::telephone).orElse(null);
    }

    @PreAuthorize(Acces.MEDECIN)
    @SchemaMapping
    public String adresse(FichePatient p) {
        return p.coordonnees().map(Coordonnees::adresse).orElse(null);
    }

    @PreAuthorize(Acces.MEDECIN)
    @SchemaMapping
    public String ville(FichePatient p) {
        return p.coordonnees().map(Coordonnees::ville).orElse(null);
    }

    @PreAuthorize(Acces.MEDECIN)
    @SchemaMapping
    public String contactUrgence(FichePatient p) {
        return p.coordonnees().map(Coordonnees::contactUrgence).orElse(null);
    }

    @PreAuthorize(Acces.MEDECIN)
    @SchemaMapping
    public List<Prescription> traitementEnCours(FichePatient p) {
        return patients.traitementEnCours(p.getId());
    }

    // ------------------------------------------------ Télémétrie (gRPC)

    @PreAuthorize(Acces.SOIGNANT)
    @SchemaMapping
    public Constante dernieresConstantes(FichePatient p) {
        return patients.dernieresConstantes(p.getId()).orElse(null);
    }

    @PreAuthorize(Acces.SOIGNANT)
    @SchemaMapping
    public List<Alerte> alertesRecentes(FichePatient p, @Argument Integer limite) {
        return patients.alertesRecentes(p.getId(), limite == null ? 5 : limite);
    }
}
