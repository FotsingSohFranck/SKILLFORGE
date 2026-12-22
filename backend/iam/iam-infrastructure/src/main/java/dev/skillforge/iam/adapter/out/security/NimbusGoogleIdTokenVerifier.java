package dev.skillforge.iam.adapter.out.security;

import dev.skillforge.common.error.UnauthorizedException;
import dev.skillforge.iam.config.GoogleAuthProperties;
import dev.skillforge.iam.domain.model.GoogleIdentity;
import dev.skillforge.iam.domain.port.out.GoogleIdTokenVerifier;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;

/**
 * Vérification réactive (non bloquante) de l'ID token Google via un décodeur Nimbus adossé
 * au JWKS public de Google. Valide la signature (RS256), l'expiration, l'émetteur et
 * l'audience (= client_id). Toute erreur devient une {@link UnauthorizedException} 401 :
 * on ne divulgue pas le détail de l'échec au client.
 */
@Component
public class NimbusGoogleIdTokenVerifier implements GoogleIdTokenVerifier {

    private static final String GOOGLE_JWKS = "https://www.googleapis.com/oauth2/v3/certs";
    private static final Set<String> GOOGLE_ISSUERS =
            Set.of("https://accounts.google.com", "accounts.google.com");

    private final ReactiveJwtDecoder decoder;

    public NimbusGoogleIdTokenVerifier(GoogleAuthProperties props) {
        NimbusReactiveJwtDecoder nimbus = NimbusReactiveJwtDecoder.withJwkSetUri(GOOGLE_JWKS).build();
        nimbus.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(),
                issuerValidator(),
                audienceValidator(props.clientId())));
        this.decoder = nimbus;
    }

    @Override
    public Mono<GoogleIdentity> verify(String idToken) {
        return decoder.decode(idToken)
                .map(jwt -> new GoogleIdentity(
                        jwt.getSubject(),
                        jwt.getClaimAsString("email"),
                        truthy(jwt.getClaim("email_verified")),
                        jwt.getClaimAsString("name")))
                .onErrorResume(e -> Mono.error(new UnauthorizedException(
                        "GOOGLE_TOKEN_INVALID", "Jeton Google invalide.")));
    }

    private static OAuth2TokenValidator<Jwt> issuerValidator() {
        OAuth2Error error = new OAuth2Error("invalid_issuer", "Émetteur Google inattendu", null);
        return jwt -> GOOGLE_ISSUERS.contains(jwt.getIssuer() == null ? null : jwt.getIssuer().toString())
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(error);
    }

    private static OAuth2TokenValidator<Jwt> audienceValidator(String clientId) {
        OAuth2Error error = new OAuth2Error("invalid_audience", "Audience (client_id) inattendue", null);
        return jwt -> {
            List<String> audiences = jwt.getAudience();
            return clientId != null && !clientId.isBlank()
                    && audiences != null && audiences.contains(clientId)
                    ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(error);
        };
    }

    /** {@code email_verified} peut être un booléen JSON ou la chaîne "true" selon les clients. */
    private static boolean truthy(Object claim) {
        return (claim instanceof Boolean b && b) || "true".equalsIgnoreCase(String.valueOf(claim));
    }
}
