package dev.skillforge.evaluation.adapter.out.persistence;

import dev.skillforge.evaluation.domain.mastery.MasteryDefaults;
import dev.skillforge.evaluation.domain.port.out.MasteryDefaultsStore;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Adaptateur R2DBC des paramètres par défaut de maîtrise (SF-101b). Table singleton (id = 1) :
 * lecture avec repli sur {@link MasteryDefaults#FALLBACK} si la ligne manque, écriture par upsert.
 */
@Component
public class MasteryDefaultsR2dbcAdapter implements MasteryDefaultsStore {

    private final DatabaseClient db;

    public MasteryDefaultsR2dbcAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<MasteryDefaults> get() {
        return db.sql("SELECT mastery_per_competency, remediation_burst, max_wrong_factor "
                        + "FROM mastery_defaults WHERE id = 1")
                .map((row, meta) -> new MasteryDefaults(
                        row.get("mastery_per_competency", Integer.class),
                        row.get("remediation_burst", Integer.class),
                        row.get("max_wrong_factor", Integer.class)))
                .one()
                .defaultIfEmpty(MasteryDefaults.FALLBACK);
    }

    @Override
    public Mono<MasteryDefaults> save(MasteryDefaults defaults) {
        return db.sql("INSERT INTO mastery_defaults "
                        + "(id, mastery_per_competency, remediation_burst, max_wrong_factor, updated_at) "
                        + "VALUES (1, :perComp, :burst, :factor, now()) "
                        + "ON CONFLICT (id) DO UPDATE SET "
                        + "mastery_per_competency = :perComp, remediation_burst = :burst, "
                        + "max_wrong_factor = :factor, updated_at = now()")
                .bind("perComp", defaults.masteryPerCompetency())
                .bind("burst", defaults.remediationBurst())
                .bind("factor", defaults.maxWrongFactor())
                .fetch().rowsUpdated()
                .thenReturn(defaults);
    }
}
