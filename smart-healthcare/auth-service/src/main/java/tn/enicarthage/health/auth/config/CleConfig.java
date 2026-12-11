package tn.enicarthage.health.auth.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.time.Clock;
import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * Paire de clés RSA créée à chaque démarrage et gardée en mémoire : seul auth-service peut
 * signer, les autres services vérifient avec la clé publique. Conséquence : les jetons émis
 * avant un redémarrage ne sont plus acceptés, il faut se reconnecter.
 */
@Configuration
public class CleConfig {

    @Bean
    RSAKey cleDeSignature() throws JOSEException {
        return new RSAKeyGenerator(2048)
                .keyID(UUID.randomUUID().toString())
                .keyUse(KeyUse.SIGNATURE)
                .generate();
    }

    @Bean
    JwtEncoder signataire(RSAKey cle) {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(cle)));
    }

    @Bean
    Clock horloge() {
        return Clock.systemUTC();
    }
}
