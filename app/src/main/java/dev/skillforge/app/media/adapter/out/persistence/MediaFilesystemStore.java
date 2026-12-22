package dev.skillforge.app.media.adapter.out.persistence;

import dev.skillforge.app.media.config.MediaProperties;
import dev.skillforge.app.media.domain.EncodedImage;
import dev.skillforge.app.media.domain.MediaStore;
import dev.skillforge.common.error.BusinessRuleException;
import dev.skillforge.common.error.NotFoundException;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Stockage des variantes WebP sur le volume de médias. Une clé = un dossier
 * {@code <root>/<key>/<width>.webp}. Toute résolution est contrainte sous la racine (anti-traversée),
 * en complément de la validation de {@link dev.skillforge.app.media.domain.MediaKey}. I/O bloquantes
 * isolées sur {@link Schedulers#boundedElastic()}.
 */
@Component
public class MediaFilesystemStore implements MediaStore {

    private final Path root;

    public MediaFilesystemStore(MediaProperties props) {
        this.root = Paths.get(props.root()).toAbsolutePath().normalize();
    }

    private Path dirFor(String key) {
        Path dir = root.resolve(key).normalize();
        if (!dir.startsWith(root)) {
            throw new BusinessRuleException("MEDIA_KEY_INVALID", "Chemin média hors racine.");
        }
        return dir;
    }

    @Override
    public Mono<Void> save(String key, EncodedImage image) {
        return Mono.<Void>fromCallable(() -> {
            Path dir = dirFor(key);
            if (Files.exists(dir)) {
                deleteRecursive(dir);
            }
            Files.createDirectories(dir);
            for (EncodedImage.Variant v : image.variants()) {
                Files.write(dir.resolve(v.width() + ".webp"), v.webp());
            }
            return null;
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<byte[]> load(String key, int width) {
        return Mono.fromCallable(() -> {
            Path dir = dirFor(key);
            if (!Files.isDirectory(dir)) {
                throw new NotFoundException("MEDIA_NOT_FOUND", "Image non trouvée.");
            }
            List<Integer> widths;
            try (Stream<Path> s = Files.list(dir)) {
                widths = s.map(p -> p.getFileName().toString())
                        .filter(n -> n.endsWith(".webp"))
                        .map(n -> n.substring(0, n.length() - ".webp".length()))
                        .filter(n -> !n.isEmpty() && n.chars().allMatch(Character::isDigit))
                        .map(Integer::parseInt)
                        .sorted()
                        .toList();
            }
            if (widths.isEmpty()) {
                throw new NotFoundException("MEDIA_NOT_FOUND", "Image non trouvée.");
            }
            int best = widths.get(widths.size() - 1);
            for (int w : widths) {
                if (w >= width) {
                    best = w;
                    break;
                }
            }
            return Files.readAllBytes(dir.resolve(best + ".webp"));
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<Void> delete(String key) {
        return Mono.<Void>fromCallable(() -> {
            Path dir = dirFor(key);
            if (Files.exists(dir)) {
                deleteRecursive(dir);
            }
            return null;
        }).subscribeOn(Schedulers.boundedElastic());
    }

    private static void deleteRecursive(Path dir) throws IOException {
        try (Stream<Path> s = Files.walk(dir)) {
            s.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.delete(p);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        }
    }
}
