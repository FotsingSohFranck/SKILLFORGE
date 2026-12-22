package dev.skillforge.analytics.it;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * Test d'intégration du tableau de bord admin (SF-97b) : flux réel WebFlux → use case → adapter
 * R2DBC → PostgreSQL 18 (Testcontainers). Valide que l'endpoint d'agrégation renvoie des
 * compteurs cohérents avec le jeu de données connu (cf. db/analytics-it.sql).
 */
@SpringBootTest(classes = AnalyticsITApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class AdminStatsIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:18"))
                    .withDatabaseName("skillforge")
                    .withInitScript("db/analytics-it.sql");

    @DynamicPropertySource
    static void r2dbcProps(DynamicPropertyRegistry registry) {
        registry.add("spring.r2dbc.url", () -> "r2dbc:postgresql://"
                + POSTGRES.getHost() + ":" + POSTGRES.getFirstMappedPort()
                + "/" + POSTGRES.getDatabaseName());
        registry.add("spring.r2dbc.username", POSTGRES::getUsername);
        registry.add("spring.r2dbc.password", POSTGRES::getPassword);
    }

    @Value("${local.server.port}")
    int port;

    WebTestClient client;

    @BeforeEach
    void setUp() {
        client = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void agrege_les_compteurs_globaux_de_la_plateforme() {
        client.get().uri("/api/v1/admin/stats")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.users").isEqualTo(3)
                .jsonPath("$.data.learners").isEqualTo(1)
                .jsonPath("$.data.instructors").isEqualTo(1)
                .jsonPath("$.data.admins").isEqualTo(1)
                .jsonPath("$.data.roadmaps").isEqualTo(2)
                .jsonPath("$.data.nodes").isEqualTo(5)
                .jsonPath("$.data.lessons").isEqualTo(7)
                .jsonPath("$.data.quizQuestions").isEqualTo(4)
                .jsonPath("$.data.examQuestions").isEqualTo(6)
                .jsonPath("$.data.masteryBanks").isEqualTo(3)
                .jsonPath("$.data.finalChallenges").isEqualTo(2);
    }
}
