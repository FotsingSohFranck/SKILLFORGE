package dev.skillforge.app.media.config;

import dev.skillforge.app.media.application.MediaService;
import dev.skillforge.app.media.domain.ImageEncoder;
import dev.skillforge.app.media.domain.ManageMediaUseCase;
import dev.skillforge.app.media.domain.MediaRegistry;
import dev.skillforge.app.media.domain.MediaStore;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Câblage des images configurables (Lot C). */
@Configuration
@EnableConfigurationProperties(MediaProperties.class)
public class MediaConfig {

    @Bean
    ManageMediaUseCase manageMediaUseCase(ImageEncoder encoder, MediaStore store, MediaRegistry registry) {
        return new MediaService(encoder, store, registry);
    }
}
