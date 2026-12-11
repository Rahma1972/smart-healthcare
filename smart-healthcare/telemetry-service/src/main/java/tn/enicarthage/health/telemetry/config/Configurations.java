package tn.enicarthage.health.telemetry.config;

import tn.enicarthage.health.telemetry.domain.Capteur;
import tn.enicarthage.health.telemetry.repository.CapteurRepository;
import tn.enicarthage.health.telemetry.service.Empreintes;
import java.time.Clock;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Configurations {

    @Bean
    Clock horloge() {
        return Clock.systemUTC();
    }

    /** Capteurs et clés de démonstration, entièrement fictifs. */
    @Bean
    CommandLineRunner initialiser(CapteurRepository capteurs) {
        return args -> {
            if (capteurs.count() == 0) {
                for (int i = 1; i <= 4; i++) {
                    capteurs.save(new Capteur("CAP-000" + i, "PAT-000" + i,
                            Empreintes.sha256("demo-cle-capteur-000" + i)));
                }
            }
        };
    }
}
