package tn.enicarthage.health.dashboard.api;

import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import tn.enicarthage.health.dashboard.domain.DemandeIntervention;
import tn.enicarthage.health.dashboard.domain.Intervention;
import tn.enicarthage.health.dashboard.domain.StatutIntervention;
import tn.enicarthage.health.dashboard.service.FichePatient;
import tn.enicarthage.health.dashboard.service.InterventionService;
import tn.enicarthage.health.dashboard.service.PatientService;

@Controller
public class InterventionController {
    private final InterventionService interventions;
    private final PatientService patients;

    public InterventionController(InterventionService interventions, PatientService patients) {
        this.interventions = interventions;
        this.patients = patients;
    }

    @PreAuthorize(Acces.INTERVENTIONS)
    @QueryMapping
    public List<Intervention> interventions(@Argument String patientId,
                                            @Argument StatutIntervention statut) {
        return interventions.chercher(patientId, statut);
    }

    @PreAuthorize(Acces.PROCESSUS)
    @MutationMapping
    public Intervention enregistrerIntervention(@Argument DemandeIntervention input) {
        return interventions.enregistrer(input);
    }

    @PreAuthorize(Acces.MEDECIN)
    @MutationMapping
    public Intervention cloturerIntervention(@Argument String id) {
        return interventions.cloturer(id);
    }

    /** Champ Intervention.patient : la fiche enrichie part de l'intervention. */
    @PreAuthorize(Acces.SOIGNANT)
    @SchemaMapping
    public FichePatient patient(Intervention intervention) {
        return patients.trouver(intervention.getPatientId()).orElse(null);
    }
}
