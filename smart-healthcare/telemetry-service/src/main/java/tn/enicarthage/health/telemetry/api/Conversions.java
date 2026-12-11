package tn.enicarthage.health.telemetry.api;

import com.google.protobuf.Timestamp;
import tn.enicarthage.health.telemetry.Alerte;
import tn.enicarthage.health.telemetry.Constante;
import tn.enicarthage.health.telemetry.Gravite;
import tn.enicarthage.health.telemetry.domain.Mesure;
import tn.enicarthage.health.telemetry.service.MesureInvalideException;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** Traduction entre les messages Protobuf (le contrat) et les entités (la base). */
final class Conversions {
    private Conversions() { }

    static Mesure versMesure(Constante c, Clock horloge) {
        if (c.getCapteurId().isBlank() || c.getPatientId().isBlank()) {
            throw new MesureInvalideException("capteur_id et patient_id sont obligatoires");
        }
        // Sans horodatage, l'heure de réception est utilisée
        Instant instant = c.hasHorodatage() ? versInstant(c.getHorodatage()) : horloge.instant();
        return new Mesure(c.getCapteurId(), c.getPatientId(),
                c.hasFrequenceCardiaque() ? c.getFrequenceCardiaque() : null,
                c.hasSpo2() ? c.getSpo2() : null,
                c.hasFrequenceRespiratoire() ? c.getFrequenceRespiratoire() : null,
                c.getChute(), instant.truncatedTo(ChronoUnit.MILLIS));
    }

    static Constante versConstante(Mesure m) {
        Constante.Builder c = Constante.newBuilder()
                .setCapteurId(m.getCapteurId())
                .setPatientId(m.getPatientId())
                .setChute(m.isChute())
                .setHorodatage(versTimestamp(m.getHorodatage()));
        if (m.getFrequenceCardiaque() != null) {
            c.setFrequenceCardiaque(m.getFrequenceCardiaque());
        }
        if (m.getSpo2() != null) {
            c.setSpo2(m.getSpo2());
        }
        if (m.getFrequenceRespiratoire() != null) {
            c.setFrequenceRespiratoire(m.getFrequenceRespiratoire());
        }
        return c.build();
    }

    static Alerte versMessage(tn.enicarthage.health.telemetry.domain.Alerte a) {
        return Alerte.newBuilder()
                .setAlerteId(a.getId())
                .setPatientId(a.getPatientId())
                .setGravite(a.getGravite() == tn.enicarthage.health.telemetry.domain.Gravite.CRITIQUE
                        ? Gravite.CRITIQUE : Gravite.MODEREE)
                .setMotif(a.getMotif())
                .setMesure(versConstante(a.getMesure()))
                .build();
    }

    static Timestamp versTimestamp(Instant instant) {
        return Timestamp.newBuilder()
                .setSeconds(instant.getEpochSecond())
                .setNanos(instant.getNano())
                .build();
    }

    private static Instant versInstant(Timestamp t) {
        // Bornes du type Timestamp : de l'an 1970 à l'an 9999, nanosecondes inférieures à 1 s
        if (t.getSeconds() <= 0 || t.getSeconds() > 253402300799L
                || t.getNanos() < 0 || t.getNanos() > 999_999_999) {
            throw new MesureInvalideException("horodatage invalide");
        }
        return Instant.ofEpochSecond(t.getSeconds(), t.getNanos());
    }
}
