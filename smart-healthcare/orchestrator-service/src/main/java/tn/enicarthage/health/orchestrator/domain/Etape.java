package tn.enicarthage.health.orchestrator.domain;

/** Dernière activité terminée par le processus ; la suivante s'en déduit. */
public enum Etape {
    /** Réception : l'alerte est enregistrée. */
    RECUE,
    /** Invocation SOAP faite : couverture connue ou à régulariser. */
    COUVERTURE_VERIFIEE,
    /** Ambulance ou rendez-vous obtenu, ou patient déjà pris en charge. */
    ACTION_REALISEE,
    /** Fiche visible sur le tableau de bord. */
    FICHE_PUBLIEE,
    /** Alerte acquittée auprès de la télémétrie. */
    ACQUITTEE
}
