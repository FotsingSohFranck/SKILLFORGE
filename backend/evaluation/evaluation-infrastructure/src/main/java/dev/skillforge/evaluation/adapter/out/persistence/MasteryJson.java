package dev.skillforge.evaluation.adapter.out.persistence;

import dev.skillforge.evaluation.domain.mastery.MasteryEvent;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

/** Sérialisation JSON (colonnes {@code jsonb}) du contexte Évaluation — maîtrise (Jackson 3). */
final class MasteryJson {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();
    private static final TypeReference<List<MasteryEvent>> EVENTS = new TypeReference<>() {
    };

    private MasteryJson() {
    }

    static String write(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (RuntimeException e) {
            throw new IllegalStateException("Sérialisation JSON impossible (mastery)", e);
        }
    }

    static <T> T read(String json, Class<T> type) {
        try {
            return MAPPER.readValue(json, type);
        } catch (RuntimeException e) {
            throw new IllegalStateException("Lecture JSON impossible (mastery)", e);
        }
    }

    static List<MasteryEvent> readEvents(String json) {
        try {
            return MAPPER.readValue(json == null ? "[]" : json, EVENTS);
        } catch (RuntimeException e) {
            throw new IllegalStateException("Lecture du journal impossible (mastery)", e);
        }
    }
}
