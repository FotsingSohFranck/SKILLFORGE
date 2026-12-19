package dev.skillforge.evaluation.domain.port.out;

import dev.skillforge.evaluation.domain.mastery.MasteryDefaults;
import reactor.core.publisher.Mono;

/** Port sortant : lecture/écriture des paramètres par défaut des épreuves de maîtrise (SF-101b). */
public interface MasteryDefaultsStore {

    /** Paramètres courants ; si aucune ligne n'existe, l'adaptateur renvoie {@link MasteryDefaults#FALLBACK}. */
    Mono<MasteryDefaults> get();

    /** Persiste les paramètres (upsert de la ligne singleton) et renvoie la valeur enregistrée. */
    Mono<MasteryDefaults> save(MasteryDefaults defaults);
}
