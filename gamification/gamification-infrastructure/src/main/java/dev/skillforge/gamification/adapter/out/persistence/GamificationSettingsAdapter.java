package dev.skillforge.gamification.adapter.out.persistence;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.skillforge.gamification.domain.model.Badge;
import dev.skillforge.gamification.domain.model.BadgeId;
import dev.skillforge.gamification.domain.model.Level;
import dev.skillforge.gamification.domain.port.out.GamificationSettingsStore;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

/**
 * Adaptateur R2DBC d'administration du barème (SF-101a). Édition via {@code UPDATE ... RETURNING}
 * (renvoie la ligne à jour). Le {@code rule_config} jsonb est (dé)sérialisé avec Jackson.
 */
@Component
public class GamificationSettingsAdapter implements GamificationSettingsStore {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final DatabaseClient db;

    public GamificationSettingsAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Flux<Level> listLevels() {
        return db.sql("SELECT code, name, min_xp, position FROM levels ORDER BY position ASC")
                .map((row, meta) -> mapLevel(row))
                .all();
    }

    @Override
    public Mono<Level> updateLevel(String code, String name, int minXp) {
        return db.sql("UPDATE levels SET name = :name, min_xp = :minXp WHERE code = :code "
                        + "RETURNING code, name, min_xp, position")
                .bind("name", name)
                .bind("minXp", minXp)
                .bind("code", code)
                .map((row, meta) -> mapLevel(row))
                .one();
    }

    @Override
    public Flux<Badge> listBadges() {
        return db.sql("SELECT id, code, name, rule_type, rule_config::text AS rule_config "
                        + "FROM badges ORDER BY rule_type, code")
                .map((row, meta) -> mapBadge(row))
                .all();
    }

    @Override
    public Mono<Badge> updateBadge(String code, String name, Map<String, Object> ruleConfig) {
        return db.sql("UPDATE badges SET name = :name, rule_config = :cfg::jsonb WHERE code = :code "
                        + "RETURNING id, code, name, rule_type, rule_config::text AS rule_config")
                .bind("name", name)
                .bind("cfg", write(ruleConfig))
                .bind("code", code)
                .map((row, meta) -> mapBadge(row))
                .one();
    }

    private static Level mapLevel(io.r2dbc.spi.Readable row) {
        Integer minXp = row.get("min_xp", Integer.class);
        Integer pos = row.get("position", Integer.class);
        return new Level(row.get("code", String.class), row.get("name", String.class),
                minXp == null ? 0 : minXp, pos == null ? 0 : pos);
    }

    private static Badge mapBadge(io.r2dbc.spi.Readable row) {
        return new Badge(
                new BadgeId(row.get("id", UUID.class)),
                row.get("code", String.class),
                row.get("name", String.class),
                row.get("rule_type", String.class),
                parse(row.get("rule_config", String.class)));
    }

    private static Map<String, Object> parse(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return MAPPER.readValue(json, MAP_TYPE);
        } catch (Exception e) {
            throw new IllegalStateException("Lecture de rule_config impossible", e);
        }
    }

    private static String write(Map<String, Object> config) {
        try {
            return MAPPER.writeValueAsString(config);
        } catch (Exception e) {
            throw new IllegalStateException("Écriture de rule_config impossible", e);
        }
    }
}
