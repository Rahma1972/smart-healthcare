package tn.enicarthage.health.dashboard.api;

import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import tn.enicarthage.health.dashboard.domain.FiltrePatient;
import tn.enicarthage.health.dashboard.service.FichePatient;
import tn.enicarthage.health.dashboard.service.PatientService;

/** Requêtes de départ sur les patients. */
@Controller
public class PatientQueryController {
    private final PatientService patients;

    public PatientQueryController(PatientService patients) {
        this.patients = patients;
    }

    @PreAuthorize(Acces.SOIGNANT)
    @QueryMapping
    public FichePatient patient(@Argument String id) {
        return patients.trouver(id).orElse(null);
    }

    @PreAuthorize(Acces.LISTE_PATIENTS)
    @QueryMapping
    public List<FichePatient> patients(@Argument FiltrePatient filtre) {
        return patients.filtrer(filtre);
    }
}
