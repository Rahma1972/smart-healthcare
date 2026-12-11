package tn.enicarthage.health.telemetry.service;

import java.util.Set;
import tn.enicarthage.health.telemetry.domain.Gravite;
import tn.enicarthage.health.telemetry.domain.TypeAnomalie;

/** Résultat de l'analyse d'une mesure anormale. */
public record Diagnostic(Gravite gravite, Set<TypeAnomalie> types, String motif) { }
