package dev.skillforge.evaluation.application;

import dev.skillforge.evaluation.domain.mastery.MasteryDefaults;
import dev.skillforge.evaluation.domain.mastery.MasteryTest;
import dev.skillforge.evaluation.domain.port.in.MasteryImport;
import dev.skillforge.evaluation.domain.port.in.MasteryImport.CompetencyImport;
import dev.skillforge.evaluation.domain.port.in.MasteryImport.OptionImport;
import dev.skillforge.evaluation.domain.port.in.MasteryImport.QuestionImport;
import dev.skillforge.evaluation.domain.port.out.MasteryDefaultsStore;
import dev.skillforge.evaluation.domain.port.out.MasteryTestImporter;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/** SF-101b : l'ingestion complète les champs absents avec les paramètres par défaut admin. */
class IngestMasteryDefaultsTest {

    private final AtomicReference<MasteryTest> saved = new AtomicReference<>();
    private final MasteryTestImporter importer = t -> {
        saved.set(t);
        return Mono.just(UUID.randomUUID());
    };

    private MasteryImport minimalImport() {
        return new MasteryImport(UUID.randomUUID(), "ref", "Titre", "Objectif", null,
                null, null, null, null,
                List.of(new CompetencyImport("c1", "Compétence 1", 100)),
                List.of(new QuestionImport("c1", 1, null, "MCQ", "Question ?", null, "just", "rem",
                        List.of(new OptionImport("A", true), new OptionImport("B", false)))));
    }

    @Test
    void applique_les_defauts_admin_quand_le_pivot_ne_precise_rien() {
        MasteryDefaultsStore store = new MasteryDefaultsStore() {
            @Override
            public Mono<MasteryDefaults> get() {
                return Mono.just(new MasteryDefaults(5, 4, 2));
            }

            @Override
            public Mono<MasteryDefaults> save(MasteryDefaults d) {
                return Mono.just(d);
            }
        };
        IngestMasteryService service = new IngestMasteryService(importer, store);

        StepVerifier.create(service.ingest(minimalImport())).expectNextCount(1).verifyComplete();

        MasteryTest t = saved.get();
        assertThat(t.masteryPerCompetency()).isEqualTo(5);
        assertThat(t.remediationBurst()).isEqualTo(4);
        // passTarget = nb de questions (1) ; maxWrong = passTarget * maxWrongFactor (2).
        assertThat(t.passTarget()).isEqualTo(1);
        assertThat(t.maxWrong()).isEqualTo(2);
    }

    @Test
    void se_rabat_sur_le_fallback_si_la_config_manque() {
        MasteryDefaultsStore store = new MasteryDefaultsStore() {
            @Override
            public Mono<MasteryDefaults> get() {
                return Mono.just(MasteryDefaults.FALLBACK);
            }

            @Override
            public Mono<MasteryDefaults> save(MasteryDefaults d) {
                return Mono.just(d);
            }
        };
        IngestMasteryService service = new IngestMasteryService(importer, store);

        StepVerifier.create(service.ingest(minimalImport())).expectNextCount(1).verifyComplete();

        MasteryTest t = saved.get();
        assertThat(t.masteryPerCompetency()).isEqualTo(3);
        assertThat(t.remediationBurst()).isEqualTo(2);
        assertThat(t.maxWrong()).isEqualTo(3); // 1 * 3
    }
}
