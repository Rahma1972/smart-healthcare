package tn.enicarthage.health.telemetry.service;

import java.util.Set;
import tn.enicarthage.health.telemetry.domain.Gravite;
import tn.enicarthage.health.telemetry.domain.TypeAnomalie;

public record Diagnostic(Gravite gravite, Set<TypeAnomalie> types, String motif) { }
