package dev.skillforge.evaluation.domain.mastery;

/**
 * Question servie par le moteur : son index dans la banque, la compétence/difficulté ciblées, et
 * si c'est une question de <b>remédiation</b> (renfort après une erreur, non notée pour la maîtrise).
 */
public record ServedQuestion(int questionIndex, String competency, int difficulty, boolean remediation) {
}
