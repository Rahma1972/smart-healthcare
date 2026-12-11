package tn.enicarthage.health.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

/** Cycle de vie du jeton de service, avec une horloge et un auth-service simulés. */
class JetonServiceTest {

    private final Horloge horloge = new Horloge();
    private int connexions;
    private boolean authEnPanne;

    private final JetonService jetons = new JetonService(() -> {
        if (authEnPanne) {
            throw new IllegalStateException("auth-service injoignable");
        }
        connexions++;
        return new JetonService.Jeton("J" + connexions,
                horloge.instant().plus(Duration.ofHours(1)));
    }, horloge, Duration.ofMinutes(5));

    @Test
    void leJetonEstDemandeUneSeuleFois() {
        assertThat(jetons.valeur()).isEqualTo("J1");
        horloge.avancer(Duration.ofMinutes(54));
        assertThat(jetons.valeur()).isEqualTo("J1");
        assertThat(connexions).isEqualTo(1);
    }

    @Test
    void ilEstRenouveleAvantSonExpiration() {
        jetons.valeur();
        horloge.avancer(Duration.ofMinutes(55));
        assertThat(jetons.valeur()).isEqualTo("J2");
    }

    @Test
    void sansAuthServiceLAncienJetonSertJusquASonExpiration() {
        jetons.valeur();
        authEnPanne = true;
        horloge.avancer(Duration.ofMinutes(59));
        assertThat(jetons.valeur()).isEqualTo("J1");

        horloge.avancer(Duration.ofMinutes(1));
        assertThatThrownBy(jetons::valeur).isInstanceOf(JetonIndisponibleException.class);

        authEnPanne = false;
        assertThat(jetons.valeur()).isEqualTo("J2");
    }

    @Test
    void sansAucunJetonLaPanneEstSignalee() {
        authEnPanne = true;
        assertThatThrownBy(jetons::valeur).isInstanceOf(JetonIndisponibleException.class);
    }

    @Test
    void apresUnRefusUnNouveauJetonEstDemande() {
        jetons.valeur();
        jetons.renouveler();
        assertThat(jetons.valeur()).isEqualTo("J2");
        assertThat(jetons.valeur()).isEqualTo("J2");
    }

    @Test
    void siLeRenouvellementDemandeEchoueLAncienJetonResteUtilise() {
        jetons.valeur();
        jetons.renouveler();
        authEnPanne = true;
        assertThat(jetons.valeur()).isEqualTo("J1");

        // La demande de renouvellement reste en attente jusqu'au retour d'auth-service
        authEnPanne = false;
        assertThat(jetons.valeur()).isEqualTo("J2");
    }

    /** Horloge avancée à la main. */
    private static final class Horloge extends Clock {
        private Instant maintenant = Instant.parse("2026-11-30T10:00:00Z");

        void avancer(Duration duree) {
            maintenant = maintenant.plus(duree);
        }

        @Override
        public Instant instant() {
            return maintenant;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
