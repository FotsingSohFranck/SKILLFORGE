package dev.skillforge.evaluation.domain.mastery;

import java.util.List;

/** Question telle que présentée à l'apprenant : sans révéler quelles options sont correctes. */
public record QuestionView(
        int index,
        String competency,
        int difficulty,
        boolean remediation,
        String type,
        String prompt,
        String code,
        List<String> options) {

    public QuestionView {
        options = List.copyOf(options);
    }
}
