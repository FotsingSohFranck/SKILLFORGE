package dev.skillforge.evaluation.application;

import dev.skillforge.common.error.BusinessRuleException;
import dev.skillforge.evaluation.domain.mastery.MasteryCompetency;
import dev.skillforge.evaluation.domain.mastery.MasteryDefaults;
import dev.skillforge.evaluation.domain.mastery.MasteryOption;
import dev.skillforge.evaluation.domain.mastery.MasteryQuestion;
import dev.skillforge.evaluation.domain.mastery.MasteryTest;
import dev.skillforge.evaluation.domain.port.in.IngestMasteryUseCase;
import dev.skillforge.evaluation.domain.port.in.MasteryImport;
import dev.skillforge.evaluation.domain.port.out.MasteryDefaultsStore;
import dev.skillforge.evaluation.domain.port.out.MasteryTestImporter;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * Construit l'épreuve de maîtrise (domaine) à partir du pivot et la confie à l'importeur. Contrôles
 * métier minimaux (la validation exhaustive est faite par la pipeline de contenu avant l'envoi).
 * Les valeurs non précisées par le pivot sont complétées par les paramètres par défaut admin (SF-101b).
 */
public class IngestMasteryService implements IngestMasteryUseCase {

    private final MasteryTestImporter importer;
    private final MasteryDefaultsStore defaultsStore;

    public IngestMasteryService(MasteryTestImporter importer, MasteryDefaultsStore defaultsStore) {
        this.importer = importer;
        this.defaultsStore = defaultsStore;
    }

    @Override
    public Mono<UUID> ingest(MasteryImport p) {
        return defaultsStore.get()
                .map(defaults -> toDomain(p, defaults))
                .flatMap(importer::save);
    }

    private MasteryTest toDomain(MasteryImport p, MasteryDefaults defaults) {
        if (p.nodeId() == null) throw new BusinessRuleException("MASTERY_INVALID", "nodeId requis");
        if (p.competencies() == null || p.competencies().isEmpty()) {
            throw new BusinessRuleException("MASTERY_INVALID", "au moins une compétence requise");
        }
        if (p.questions() == null || p.questions().isEmpty()) {
            throw new BusinessRuleException("MASTERY_INVALID", "au moins une question requise");
        }
        List<MasteryCompetency> comps = p.competencies().stream()
                .map(c -> new MasteryCompetency(c.key(), c.label(), c.weight() == null ? 0 : c.weight()))
                .toList();
        List<MasteryQuestion> questions = p.questions().stream().map(this::toQuestion).toList();
        int passTarget = p.passTarget() == null ? questions.size() : p.passTarget();
        int perComp = p.masteryPerCompetency() == null ? defaults.masteryPerCompetency() : p.masteryPerCompetency();
        int burst = p.remediationBurst() == null ? defaults.remediationBurst() : p.remediationBurst();
        int maxWrong = p.maxWrong() == null ? passTarget * defaults.maxWrongFactor() : p.maxWrong();
        // id null : la clé est générée par la base (uuidv7). nodeId porté par le pivot.
        return new MasteryTest(null, p.nodeId(), p.title(), p.objective(), p.introConcept(), passTarget,
                perComp, burst, maxWrong, comps, questions);
    }

    private MasteryQuestion toQuestion(MasteryImport.QuestionImport q) {
        List<MasteryOption> options = q.options().stream()
                .map(o -> new MasteryOption(o.label(), Boolean.TRUE.equals(o.correct())))
                .toList();
        return new MasteryQuestion(q.competency(), q.difficulty() == null ? 1 : q.difficulty(),
                q.subtheme(), q.type() == null ? "MCQ" : q.type(), q.prompt(), q.code(),
                q.justification(), q.remediation(), options);
    }
}
