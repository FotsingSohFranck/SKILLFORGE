package dev.skillforge.iam.domain.port.in;

import dev.skillforge.iam.domain.model.AuthTokens;
import reactor.core.publisher.Mono;

/**
 * Connexion via Google : vérifie l'ID token, retrouve ou crée l'utilisateur,
 * puis émet une paire de jetons SkillForge (access + refresh).
 */
public interface LoginWithGoogleUseCase {
    Mono<AuthTokens> login(String idToken);
}
