package dev.skillforge.evaluation.application;

import dev.skillforge.common.error.BusinessRuleException;
import dev.skillforge.evaluation.domain.mastery.MasteryCompetency;
import dev.skillforge.evaluation.domain.mastery.MasteryOption;
import dev.skillforge.evaluation.domain.mastery.MasteryQuestion;
import dev.skillforge.evaluation.domain.mastery.MasteryTest;
import dev.skillforge.evaluation.domain.port.in.IngestMasteryUseCase;
import dev.skillforge.evaluation.domain.port.in.MasteryImport;
import dev.skillforge.evaluation.domain.port.out.MasteryTestImporter;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * Construit l'épreuve de maîtrise (domaine) à partir du pivot et la confie à l'importeur. Contrôles
 * métier minimaux (la validation exhaustive est faite par la pipeline de contenu avant l'envoi).
 */
public class IngestMasteryService implements IngestMasteryUseCase {

    private final MasteryTestImporter importer;

    public IngestMasteryService(MasteryTestImporter importer) {
        this.importer = importer;
    }

    @Override
    public Mono<UUID> ingest(MasteryImport p) {
        return Mono.fromCallable(() -> toDomain(p)).flatMap(importer::save);
    }

    private MasteryTest toDomain(MasteryImport p) {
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
        int perComp = p.masteryPerCompetency() == null ? 3 : p.masteryPerCompetency();
        int burst = p.remediationBurst() == null ? 2 : p.remediationBurst();
        int maxWrong = p.maxWrong() == null ? passTarget * 3 : p.maxWrong();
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
