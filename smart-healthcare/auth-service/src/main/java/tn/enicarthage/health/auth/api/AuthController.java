package tn.enicarthage.health.auth.api;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.enicarthage.health.auth.domain.Utilisateur;
import tn.enicarthage.health.auth.service.ConnexionUtilisateur;
import tn.enicarthage.health.auth.service.EmetteurJetons;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentification")
public class AuthController {
    private final ConnexionUtilisateur connexion;
    private final EmetteurJetons emetteur;
    private final Map<String, Object> clesPubliques;

    public AuthController(ConnexionUtilisateur connexion, EmetteurJetons emetteur, RSAKey cle) {
        this.connexion = connexion;
        this.emetteur = emetteur;
        // toPublicJWKSet retire la partie privée de la clé
        this.clesPubliques = new JWKSet(cle).toPublicJWKSet().toJSONObject();
    }

    @PostMapping("/login")
    @Operation(summary = "Se connecter et obtenir un jeton")
    @ApiResponse(responseCode = "200", description = "Jeton signé")
    @ApiResponse(responseCode = "400", description = "Champ manquant", content = {})
    @ApiResponse(responseCode = "401", description = "Identifiants refusés", content = {})
    public ResponseEntity<ReponseConnexion> connecter(@Valid @RequestBody Identifiants demande) {
        Utilisateur utilisateur = connexion
                .verifier(demande.identifiant(), demande.motDePasse())
                .orElse(null);
        if (utilisateur == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new ReponseConnexion(emetteur.emettre(utilisateur), "Bearer",
                        emetteur.dureeEnSecondes(), utilisateur.getRole(),
                        utilisateur.getPatientId()));
    }

    @GetMapping("/jwks")
    @Operation(summary = "Clés publiques de vérification (format JWK Set)")
    public Map<String, Object> cles() {
        return clesPubliques;
    }
}
