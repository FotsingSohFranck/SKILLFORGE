package dev.skillforge.iam.domain.port.out;

import dev.skillforge.iam.domain.model.GoogleIdentity;
import reactor.core.publisher.Mono;

/**
 * Port sortant : vérification d'un ID token Google (signature, émetteur, audience, expiration)
 * et extraction de l'identité. Émet une erreur 401 si le jeton est invalide.
 */
public interface GoogleIdTokenVerifier {
    Mono<GoogleIdentity> verify(String idToken);
}
