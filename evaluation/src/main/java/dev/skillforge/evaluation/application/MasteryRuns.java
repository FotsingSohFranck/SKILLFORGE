package dev.skillforge.evaluation.application;

import dev.skillforge.evaluation.domain.mastery.MasteryEvent;
import dev.skillforge.evaluation.domain.mastery.MasteryOption;
import dev.skillforge.evaluation.domain.mastery.MasteryQuestion;
import dev.skillforge.evaluation.domain.mastery.MasteryRun;
import dev.skillforge.evaluation.domain.mastery.MasteryStep;
import dev.skillforge.evaluation.domain.mastery.MasteryTest;
import dev.skillforge.evaluation.domain.mastery.QuestionView;
import dev.skillforge.evaluation.domain.mastery.ServedQuestion;

import java.util.List;

/** Fonctions partagées du moteur de maîtrise : reconstruction par rejeu et projection d'étape. */
final class MasteryRuns {

    private MasteryRuns() {
    }

    /**
     * Reconstruit l'état d'une tentative en rejouant son journal dans un moteur neuf. Déterministe :
     * {@code next()} choisit toujours la même question, {@code answer()} applique la réponse journalisée.
     */
    static MasteryRun replay(MasteryTest test, List<MasteryEvent> events) {
        MasteryRun run = new MasteryRun(test);
        for (MasteryEvent e : events) {
            if (run.next() == null) break; // journal plus long que l'épreuve : on s'arrête à la fin
            run.answer(e.correct());
        }
        return run;
    }

    /** Projette la question courante (sans correction) et les compteurs en une étape cliente. */
    static MasteryStep step(MasteryRun run, MasteryTest test) {
        ServedQuestion s = run.next();
        QuestionView view = null;
        if (s != null) {
            MasteryQuestion q = test.questions().get(s.questionIndex());
            view = new QuestionView(s.questionIndex(), s.competency(), s.difficulty(), s.remediation(),
                    q.type(), q.prompt(), q.code(), q.options().stream().map(MasteryOption::label).toList());
        }
        return new MasteryStep(run.status(), run.served(), run.correctTotal(), run.wrongTotal(),
                run.masteryProgress(), run.competencyBreakdown(), view);
    }
}
