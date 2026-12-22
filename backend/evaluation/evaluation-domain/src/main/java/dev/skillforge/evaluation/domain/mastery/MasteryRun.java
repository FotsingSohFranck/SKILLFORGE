package dev.skillforge.evaluation.domain.mastery;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Déroulé (état) d'une tentative d'épreuve de maîtrise — le moteur adaptatif de SF-95.
 *
 * <p>Principe : pour chaque compétence (dans l'ordre déclaré) et chaque palier de difficulté
 * présent, l'apprenant doit accumuler {@code masteryPerCompetency} bonnes réponses. On sert donc
 * les questions par difficulté croissante, compétence après compétence. Une bonne réponse fait
 * progresser la maîtrise ; une mauvaise ne la fait <b>pas</b> progresser (il faudra d'autres
 * bonnes) et injecte en plus {@code remediationBurst} questions de <b>renfort</b> (non notées).
 *
 * <p>Conséquence recherchée (SF-95) : le chemin « tout juste » sert exactement
 * {@code Σ(paliers × masteryPerCompetency)} questions (~100-150) ; multiplier les erreurs gonfle le
 * total (renforts + bonnes réponses à re-obtenir) jusqu'à 400-600, voire l'échec au-delà de
 * {@code maxWrong}.
 *
 * <p>Objet mutable, piloté par la couche application (une tentative = un {@code MasteryRun}).
 */
public final class MasteryRun {

    private final MasteryTest test;
    private final int masteryPerCompetency;
    private final int remediationBurst;
    private final int maxWrong;

    private final List<String> competencyOrder = new ArrayList<>();
    private final Map<String, List<Integer>> tiers = new LinkedHashMap<>();
    private final Map<String, Map<Integer, Integer>> correct = new LinkedHashMap<>();
    private final Map<String, Map<Integer, Deque<Integer>>> pool = new LinkedHashMap<>();
    private final Map<String, Map<Integer, List<Integer>>> all = new LinkedHashMap<>();
    private final Map<String, Map<Integer, Integer>> recycle = new LinkedHashMap<>();

    private int served;
    private int correctTotal;
    private int wrongTotal;
    private int pendingRemediation;
    private MasteryStatus status = MasteryStatus.IN_PROGRESS;
    private ServedQuestion current;

    public MasteryRun(MasteryTest test) {
        this.test = test;
        this.masteryPerCompetency = test.masteryPerCompetency();
        this.remediationBurst = Math.max(0, test.remediationBurst());
        this.maxWrong = test.maxWrong() > 0 ? test.maxWrong() : Integer.MAX_VALUE;
        index(test);
    }

    private void index(MasteryTest test) {
        for (MasteryCompetency c : test.competencies()) {
            competencyOrder.add(c.key());
            tiers.put(c.key(), new ArrayList<>());
            correct.put(c.key(), new LinkedHashMap<>());
            pool.put(c.key(), new LinkedHashMap<>());
            all.put(c.key(), new LinkedHashMap<>());
            recycle.put(c.key(), new LinkedHashMap<>());
        }
        Map<String, TreeSet<Integer>> difficulties = new LinkedHashMap<>();
        for (int i = 0; i < test.questions().size(); i++) {
            MasteryQuestion q = test.questions().get(i);
            if (!pool.containsKey(q.competency())) continue; // compétence non déclarée : ignorée
            difficulties.computeIfAbsent(q.competency(), k -> new TreeSet<>()).add(q.difficulty());
            pool.get(q.competency()).computeIfAbsent(q.difficulty(), k -> new ArrayDeque<>()).add(i);
            all.get(q.competency()).computeIfAbsent(q.difficulty(), k -> new ArrayList<>()).add(i);
        }
        for (var e : difficulties.entrySet()) {
            for (int t : e.getValue()) {
                tiers.get(e.getKey()).add(t);
                correct.get(e.getKey()).put(t, 0);
                recycle.get(e.getKey()).put(t, 0);
            }
        }
    }

    /** Prochaine question à servir, ou {@code null} si l'épreuve est terminée (réussie ou échouée). */
    public ServedQuestion next() {
        if (status != MasteryStatus.IN_PROGRESS) return null;
        long[] target = currentTarget();
        if (target == null) {
            status = MasteryStatus.PASSED;
            pendingRemediation = 0;
            current = null;
            return null;
        }
        String c = competencyOrder.get((int) target[0]);
        int t = (int) target[1];
        boolean remediation = pendingRemediation > 0;
        current = new ServedQuestion(pick(c, t), c, t, remediation);
        return current;
    }

    /**
     * Enregistre la réponse à la question servie. Pour une question notée, {@code correct} fait
     * progresser (ou non) la maîtrise ; pour une question de remédiation, l'argument est ignoré
     * (simple accusé de lecture du renfort).
     */
    public void answer(boolean correct) {
        if (status != MasteryStatus.IN_PROGRESS) throw new IllegalStateException("épreuve terminée");
        if (current == null) throw new IllegalStateException("aucune question servie");
        ServedQuestion s = current;
        current = null;
        served++;
        if (s.remediation()) {
            pendingRemediation = Math.max(0, pendingRemediation - 1);
            return;
        }
        if (correct) {
            correctTotal++;
            this.correct.get(s.competency()).merge(s.difficulty(), 1, Integer::sum);
        } else {
            wrongTotal++;
            pendingRemediation += remediationBurst;
            if (wrongTotal > maxWrong) status = MasteryStatus.FAILED;
        }
    }

    /** Première (compétence, palier) non encore maîtrisée, ou {@code null} si tout est maîtrisé. */
    private long[] currentTarget() {
        for (int ci = 0; ci < competencyOrder.size(); ci++) {
            String c = competencyOrder.get(ci);
            for (int t : tiers.get(c)) {
                if (correct.get(c).get(t) < masteryPerCompetency) return new long[] {ci, t};
            }
        }
        return null;
    }

    /** Un index de question pour (compétence, palier) : puise dans le pool, recycle si épuisé. */
    private int pick(String c, int t, boolean... unused) {
        Deque<Integer> p = pool.get(c).get(t);
        if (p != null && !p.isEmpty()) return p.poll();
        List<Integer> list = all.get(c).get(t);
        int ptr = recycle.get(c).get(t);
        recycle.get(c).put(t, (ptr + 1) % list.size());
        return list.get(ptr % list.size());
    }

    private int pick(String c, int t) {
        return pick(c, t, false);
    }

    public MasteryTest test() {
        return test;
    }

    public MasteryStatus status() {
        return status;
    }

    public int served() {
        return served;
    }

    public int correctTotal() {
        return correctTotal;
    }

    public int wrongTotal() {
        return wrongTotal;
    }

    /** Nombre de compétences actuellement maîtrisées (tous paliers au seuil). */
    public int masteredCompetencies() {
        int n = 0;
        for (String c : competencyOrder) {
            boolean done = true;
            for (int t : tiers.get(c)) if (correct.get(c).get(t) < masteryPerCompetency) done = false;
            if (done) n++;
        }
        return n;
    }

    /** Progression globale de maîtrise sur [0,1] (paliers maîtrisés / paliers totaux). */
    public double masteryProgress() {
        int total = 0;
        int done = 0;
        for (String c : competencyOrder) {
            for (int t : tiers.get(c)) {
                total++;
                if (correct.get(c).get(t) >= masteryPerCompetency) done++;
            }
        }
        return total == 0 ? 1.0 : (double) done / total;
    }

    /** Détail par compétence (paliers maîtrisés / total) pour l'écran de résultat (SF-95e). */
    public java.util.List<MasteryCompetencyProgress> competencyBreakdown() {
        java.util.List<MasteryCompetencyProgress> out = new ArrayList<>();
        for (String c : competencyOrder) {
            int total = tiers.get(c).size();
            int mastered = 0;
            for (int t : tiers.get(c)) {
                if (correct.get(c).get(t) >= masteryPerCompetency) mastered++;
            }
            out.add(new MasteryCompetencyProgress(c, mastered, total));
        }
        return out;
    }
}
