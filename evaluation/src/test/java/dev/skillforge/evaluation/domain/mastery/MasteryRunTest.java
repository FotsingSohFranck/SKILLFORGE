package dev.skillforge.evaluation.domain.mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Prouve la mécanique adaptative de SF-95 : le chemin « tout juste » sert exactement le quota de
 * maîtrise (~100), tandis que multiplier les erreurs gonfle le nombre de questions (400-600), et
 * qu'un apprenant qui échoue systématiquement finit par épuiser le budget d'erreurs.
 */
class MasteryRunTest {

    private static final int COMPS = 4;
    private static final int TIERS = 3;
    private static final int M = 9; // masteryPerCompetency → chemin propre = 4 × 3 × 9 = 108

    /** Banque synthétique : 4 compétences × 3 paliers × 12 questions binaires (option 0 correcte). */
    private MasteryTest bank(int maxWrong) {
        List<MasteryCompetency> comps = new ArrayList<>();
        List<MasteryQuestion> qs = new ArrayList<>();
        int[] weights = {25, 25, 25, 25};
        for (int c = 0; c < COMPS; c++) {
            String key = "c" + c;
            comps.add(new MasteryCompetency(key, "Compétence " + c, weights[c]));
            for (int d = 1; d <= TIERS; d++) {
                for (int n = 0; n < 12; n++) {
                    qs.add(new MasteryQuestion(key, d, "st", "MCQ", "q" + c + d + n, null, "just", "rem",
                            List.of(new MasteryOption("bonne", true), new MasteryOption("mauvaise", false))));
                }
            }
        }
        return new MasteryTest(UUID.randomUUID(), UUID.randomUUID(), "Épreuve", "obj", null, 108, M, 2, maxWrong, comps, qs);
    }

    @Test
    void chemin_tout_juste_sert_exactement_le_quota_de_maitrise() {
        MasteryRun run = new MasteryRun(bank(10_000));
        while (run.next() != null) run.answer(true);

        assertEquals(MasteryStatus.PASSED, run.status());
        assertEquals(COMPS * TIERS * M, run.served(), "chemin propre = Σ(paliers × M) = 108");
        assertEquals(108, run.correctTotal());
        assertEquals(0, run.wrongTotal());
        assertEquals(COMPS, run.masteredCompetencies());
        assertEquals(1.0, run.masteryProgress(), 1e-9);
    }

    @Test
    void les_erreurs_gonflent_fortement_le_nombre_de_questions() {
        MasteryRun run = new MasteryRun(bank(10_000));
        int graded = 0;
        ServedQuestion q;
        while ((q = run.next()) != null) {
            if (q.remediation()) {
                run.answer(true); // accusé de lecture du renfort (non noté)
            } else {
                boolean correct = (graded++ % 5) < 2; // ~40 % de bonnes réponses
                run.answer(correct);
            }
        }
        assertEquals(MasteryStatus.PASSED, run.status(), "persévérant → finit par réussir");
        assertEquals(108, run.correctTotal(), "il faut toujours 108 bonnes réponses pour maîtriser");
        assertTrue(run.served() > 300,
                "les erreurs + remédiations doivent gonfler le total (observé : " + run.served() + ")");
    }

    @Test
    void echec_systematique_epuise_le_budget_d_erreurs() {
        MasteryRun run = new MasteryRun(bank(50));
        ServedQuestion q;
        while ((q = run.next()) != null) {
            run.answer(q.remediation()); // renfort acquitté ; question notée toujours fausse
        }
        assertEquals(MasteryStatus.FAILED, run.status());
        assertTrue(run.wrongTotal() > 50, "dépasse maxWrong");
        assertTrue(run.served() < 1000, "l'épreuve s'arrête, elle ne boucle pas indéfiniment");
    }
}
