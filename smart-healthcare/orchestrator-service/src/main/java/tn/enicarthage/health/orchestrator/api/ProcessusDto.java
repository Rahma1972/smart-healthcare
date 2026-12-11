package tn.enicarthage.health.orchestrator.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import tn.enicarthage.health.orchestrator.domain.Etape;
import tn.enicarthage.health.orchestrator.domain.Gravite;
import tn.enicarthage.health.orchestrator.domain.InstanceProcessus;
import tn.enicarthage.health.orchestrator.domain.StatutCouverture;
import tn.enicarthage.health.orchestrator.domain.StatutProcessus;
import tn.enicarthage.health.orchestrator.domain.TypeIntervention;

/** État d'une instance du processus ; les champs pas encore connus sont absents. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProcessusDto(
        String alerteId,
        String patientId,
        Gravite gravite,
        String motif,
        Etape etape,
        StatutProcessus statut,
        StatutCouverture couverture,
        String motifCouverture,
        Gravite graviteIntervention,
        TypeIntervention type,
        String referenceExterne,
        String ficheId,
        int echecs,
        String derniereErreur,
        Instant prochaineTentative,
        Instant recueLe) {

    static ProcessusDto de(InstanceProcessus i) {
        return new ProcessusDto(i.getAlerteId(), i.getPatientId(), i.getGravite(), i.getMotif(),
                i.getEtape(), i.getStatut(), i.getCouverture(), i.getMotifCouverture(),
                i.getGraviteIntervention(), i.getType(), i.getReferenceExterne(),
                i.getFicheId(), i.getEchecs(), i.getDerniereErreur(),
                i.getProchaineTentative(), i.getRecueLe());
    }
}
