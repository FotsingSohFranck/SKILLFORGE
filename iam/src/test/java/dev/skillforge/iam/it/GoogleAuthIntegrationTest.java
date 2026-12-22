package dev.skillforge.iam.it;

import dev.skillforge.common.api.ApiResponse;
import dev.skillforge.iam.adapter.in.web.dto.TokensResponse;
import dev.skillforge.iam.domain.model.GoogleIdentity;
import dev.skillforge.iam.domain.port.out.GoogleIdTokenVerifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import reactor.core.publisher.Mono;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Test d'intégration de la connexion Google : POST /api/v1/auth/google → jetons → /me,
 * avec un {@link GoogleIdTokenVerifier} factice (@Primary) à la place du vérificateur Nimbus,
 * pour ne pas dépendre d'un vrai jeton signé par Google.
 */
@SpringBootTest(classes = IamITApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(GoogleAuthIntegrationTest.FakeGoogleConfig.class)
@Testcontainers
class GoogleAuthIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:18"))
                    .withDatabaseName("skillforge")
                    .withInitScript("db/iam-it.sql");

    @DynamicPropertySource
    static void r2dbcProps(DynamicPropertyRegistry registry) {
        registry.add("spring.r2dbc.url", () -> "r2dbc:postgresql://"
                + POSTGRES.getHost() + ":" + POSTGRES.getFirstMappedPort()
                + "/" + POSTGRES.getDatabaseName());
        registry.add("spring.r2dbc.username", POSTGRES::getUsername);
        registry.add("spring.r2dbc.password", POSTGRES::getPassword);
    }

    private static final ParameterizedTypeReference<ApiResponse<TokensResponse>> TOKENS =
            new ParameterizedTypeReference<>() {
            };

    @Value("${local.server.port}")
    int port;

    WebTestClient client;

    @BeforeEach
    void setUp() {
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    @Test
    void connexion_google_cree_le_compte_puis_donne_acces_a_me() {
        // 1) /auth/google (public) -> 200 + jetons (compte créé à la volée)
        ApiResponse<TokensResponse> body = client.post().uri("/api/v1/auth/google")
                .bodyValue(Map.of("idToken", "fake-google-id-token"))
                .exchange()
                .expectStatus().isOk()
                .expectBody(TOKENS)
                .returnResult().getResponseBody();
        assertNotNull(body);
        assertNotNull(body.data());
        TokensResponse tokens = body.data();
        assertNotNull(tokens.accessToken());
        assertNotNull(tokens.refreshToken());

        // 2) /me avec le jeton d'accès -> 200, e-mail Google, rôle LEARNER
        client.get().uri("/api/v1/auth/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.accessToken())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.email").isEqualTo("google.user@demo.dev")
                .jsonPath("$.data.roles[0]").isEqualTo("LEARNER");

        // 3) Deuxième connexion Google : même compte, pas de doublon -> 200
        client.post().uri("/api/v1/auth/google")
                .bodyValue(Map.of("idToken", "fake-google-id-token"))
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void auth_google_sans_jeton_est_rejete_en_400() {
        client.post().uri("/api/v1/auth/google")
                .bodyValue(Map.of("idToken", ""))
                .exchange()
                .expectStatus().isBadRequest();
    }

    /** Vérificateur factice : tout jeton non vide renvoie une identité Google vérifiée fixe. */
    @TestConfiguration
    static class FakeGoogleConfig {
        @Bean
        @Primary
        GoogleIdTokenVerifier fakeGoogleVerifier() {
            return token -> Mono.just(
                    new GoogleIdentity("google-sub-it", "google.user@demo.dev", true, "Google User"));
        }
    }
}
