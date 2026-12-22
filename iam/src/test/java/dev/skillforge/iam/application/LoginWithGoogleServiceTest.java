package dev.skillforge.iam.application;

import dev.skillforge.common.error.UnauthorizedException;
import dev.skillforge.iam.domain.model.AccessToken;
import dev.skillforge.iam.domain.model.Email;
import dev.skillforge.iam.domain.model.GoogleIdentity;
import dev.skillforge.iam.domain.model.PasswordHash;
import dev.skillforge.iam.domain.model.RoleCode;
import dev.skillforge.iam.domain.model.User;
import dev.skillforge.iam.domain.port.out.AccessTokenIssuer;
import dev.skillforge.iam.domain.port.out.GoogleIdTokenVerifier;
import dev.skillforge.iam.domain.port.out.RefreshTokenStore;
import dev.skillforge.iam.domain.model.UserId;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests du service de connexion Google (trouver-ou-créer + liaison par e-mail). */
class LoginWithGoogleServiceTest {

    private final AccessTokenIssuer accessIssuer =
            user -> new AccessToken("access-" + user.id().value(), 3600);
    private final RefreshTokenStore refreshStore = new RefreshTokenStore() {
        @Override
        public Mono<String> issue(UserId userId) {
            return Mono.just("refresh-" + userId.value());
        }

        @Override
        public Mono<UserId> rotate(String rawToken) {
            return Mono.empty();
        }

        @Override
        public Mono<Void> revoke(String rawToken) {
            return Mono.empty();
        }
    };

    private GoogleIdTokenVerifier verifierOf(GoogleIdentity identity) {
        return token -> Mono.just(identity);
    }

    @Test
    void cree_un_LEARNER_quand_le_compte_est_inconnu() {
        var repo = new IamServicesTest.InMemoryUserRepository();
        var service = new LoginWithGoogleService(
                verifierOf(new GoogleIdentity("google-123", "New.User@Gmail.com", true, "New User")),
                repo, accessIssuer, refreshStore);

        StepVerifier.create(service.login("fake-token"))
                .assertNext(tokens -> {
                    assertNotNull(tokens.accessToken());
                    assertNotNull(tokens.refreshToken());
                    assertEquals("Bearer", tokens.tokenType());
                })
                .verifyComplete();

        User created = repo.findByEmail(new Email("new.user@gmail.com")).block();
        assertNotNull(created);
        assertEquals("google-123", created.googleSub());
        assertTrue(created.hasRole(RoleCode.LEARNER));
        assertTrue(created.enabled());
        assertEquals("New User", created.displayName());
    }

    @Test
    void relie_le_compte_google_a_un_utilisateur_existant_par_email() {
        var repo = new IamServicesTest.InMemoryUserRepository();
        repo.save(User.register(new Email("marc@demo.dev"), new PasswordHash("H:x"), "Marc")).block();
        var service = new LoginWithGoogleService(
                verifierOf(new GoogleIdentity("google-xyz", "marc@demo.dev", true, "Marc G")),
                repo, accessIssuer, refreshStore);

        StepVerifier.create(service.login("fake-token"))
                .expectNextCount(1)
                .verifyComplete();

        // Pas de doublon : même utilisateur, désormais lié au sub Google.
        assertEquals(1, repo.byEmail.size());
        User linked = repo.findByEmail(new Email("marc@demo.dev")).block();
        assertNotNull(linked);
        assertEquals("google-xyz", linked.googleSub());
    }

    @Test
    void connecte_directement_un_compte_deja_lie_au_sub() {
        var repo = new IamServicesTest.InMemoryUserRepository();
        repo.save(User.registerFromGoogle(new Email("lea@demo.dev"), "Léa", "google-777")).block();
        int before = repo.byId.size();
        var service = new LoginWithGoogleService(
                verifierOf(new GoogleIdentity("google-777", "lea@demo.dev", true, "Léa")),
                repo, accessIssuer, refreshStore);

        StepVerifier.create(service.login("fake-token"))
                .expectNextCount(1)
                .verifyComplete();

        assertEquals(before, repo.byId.size(), "aucun compte créé");
    }

    @Test
    void refuse_un_email_non_verifie() {
        var repo = new IamServicesTest.InMemoryUserRepository();
        var service = new LoginWithGoogleService(
                verifierOf(new GoogleIdentity("google-1", "x@demo.dev", false, "X")),
                repo, accessIssuer, refreshStore);

        StepVerifier.create(service.login("fake-token"))
                .expectErrorMatches(e -> e instanceof UnauthorizedException u
                        && u.code().equals("GOOGLE_EMAIL_UNVERIFIED"))
                .verify();
        assertEquals(0, repo.byId.size());
    }

    @Test
    void refuse_un_compte_desactive() {
        var repo = new IamServicesTest.InMemoryUserRepository();
        var disabled = new User(new UserId(java.util.UUID.fromString(
                "01940000-0000-7000-8000-0000000000d1")),
                new Email("off@demo.dev"), null, "Off", false,
                java.util.EnumSet.of(RoleCode.LEARNER), "google-off");
        repo.save(disabled).block();
        var service = new LoginWithGoogleService(
                verifierOf(new GoogleIdentity("google-off", "off@demo.dev", true, "Off")),
                repo, accessIssuer, refreshStore);

        StepVerifier.create(service.login("fake-token"))
                .expectErrorMatches(e -> e instanceof UnauthorizedException u
                        && u.code().equals("ACCOUNT_DISABLED"))
                .verify();
    }
}
