package dev.skillforge.app.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.util.unit.DataSize;
import org.springframework.web.reactive.config.WebFluxConfigurer;

/**
 * Relève la taille max des corps décodés en mémoire sur les <b>codecs serveur</b> WebFlux.
 * Nécessaire pour l'import d'un parcours complet via l'UI admin
 * ({@code POST /api/v1/admin/import/parcours}) : un bundle dépasse la limite par défaut de 256 Ko,
 * ce qui provoquerait un {@code 413 Content Too Large}.
 *
 * <p>On fixe la limite explicitement ici (plutôt que via la seule propriété
 * {@code spring.codec.max-in-memory-size}) pour garantir son application au décodeur de requêtes
 * côté serveur. Un simple bean {@link WebFluxConfigurer} est additif : il ne désactive pas
 * l'autoconfiguration WebFlux de Spring Boot (seul {@code @EnableWebFlux} le ferait).
 */
@Configuration
public class WebCodecConfig implements WebFluxConfigurer {

    private final int maxInMemoryBytes;

    public WebCodecConfig(@Value("${spring.codec.max-in-memory-size:16MB}") DataSize maxInMemorySize) {
        this.maxInMemoryBytes = (int) maxInMemorySize.toBytes();
    }

    @Override
    public void configureHttpMessageCodecs(ServerCodecConfigurer configurer) {
        configurer.defaultCodecs().maxInMemorySize(maxInMemoryBytes);
    }
}
