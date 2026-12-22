package dev.skillforge.iam.application;

import dev.skillforge.common.error.UnauthorizedException;
import dev.skillforge.iam.domain.model.AccessToken;
import dev.skillforge.iam.domain.model.AuthTokens;
import dev.skillforge.iam.domain.model.Email;
import dev.skillforge.iam.domain.model.GoogleIdentity;
import dev.skillforge.iam.domain.model.User;
import dev.skillforge.iam.domain.port.in.LoginWithGoogleUseCase;
import dev.skillforge.iam.domain.port.out.AccessTokenIssuer;
import dev.skillforge.iam.domain.port.out.GoogleIdTokenVerifier;
import dev.skillforge.iam.domain.port.out.RefreshTokenStore;
import dev.skillforge.iam.domain.port.out.UserRepository;
import reactor.core.publisher.Mono;

/**
 * Connexion Google : vérifie l'ID token, puis applique la stratégie « trouver-ou-créer » —
 * <ol>
 *   <li>compte déjà lié au {@code sub} Google → connexion directe ;</li>
 *   <li>sinon, e-mail (vérifié) déjà connu → liaison du compte Google à l'existant ;</li>
 *   <li>sinon, création d'un nouvel apprenant (sans mot de passe local).</li>
 * </ol>
 * Puis émet une paire de jetons SkillForge, comme la connexion classique.
 */
public class LoginWithGoogleService implements LoginWithGoogleUseCase {

    private final GoogleIdTokenVerifier verifier;
    private final UserRepository users;
    private final AccessTokenIssuer accessTokenIssuer;
    private final RefreshTokenStore refreshTokenStore;

    public LoginWithGoogleService(GoogleIdTokenVerifier verifier, UserRepository users,
                                  AccessTokenIssuer accessTokenIssuer, RefreshTokenStore refreshTokenStore) {
        this.verifier = verifier;
        this.users = users;
        this.accessTokenIssuer = accessTokenIssuer;
        this.refreshTokenStore = refreshTokenStore;
    }

    @Override
    public Mono<AuthTokens> login(String idToken) {
        return verifier.verify(idToken)
                .flatMap(identity -> {
                    if (!identity.emailVerified()) {
                        return Mono.error(new UnauthorizedException(
                                "GOOGLE_EMAIL_UNVERIFIED", "L'e-mail Google n'est pas vérifié."));
                    }
                    return resolveUser(identity);
                })
                .flatMap(this::issueTokens);
    }

    /** (1) compte lié au sub Google, sinon (2)/(3) liaison ou création par e-mail. */
    private Mono<User> resolveUser(GoogleIdentity identity) {
        return users.findByGoogleSub(identity.sub())
                .switchIfEmpty(Mono.defer(() -> linkOrCreate(identity)));
    }

    private Mono<User> linkOrCreate(GoogleIdentity identity) {
        Email email = new Email(identity.email());
        return users.findByEmail(email)
                .flatMap(existing -> users.linkGoogleAccount(existing.id(), identity.sub())
                        .thenReturn(existing))
                .switchIfEmpty(Mono.defer(() -> {
                    String displayName = identity.name() == null || identity.name().isBlank()
                            ? email.value()
                            : identity.name().trim();
                    return users.save(User.registerFromGoogle(email, displayName, identity.sub()));
                }));
    }

    private Mono<AuthTokens> issueTokens(User user) {
        if (!user.enabled()) {
            return Mono.error(new UnauthorizedException("ACCOUNT_DISABLED", "Ce compte est désactivé."));
        }
        AccessToken access = accessTokenIssuer.issue(user);
        return refreshTokenStore.issue(user.id())
                .map(refresh -> AuthTokens.bearer(access.value(), refresh, access.expiresInSeconds()));
    }
}
