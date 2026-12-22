package dev.skillforge.app.media.adapter.in.web;

import dev.skillforge.app.media.adapter.in.web.dto.MediaOverrideDto;
import dev.skillforge.app.media.config.MediaProperties;
import dev.skillforge.app.media.domain.ManageMediaUseCase;
import dev.skillforge.common.api.ApiResponse;
import dev.skillforge.common.error.BusinessRuleException;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Administration des images configurables (Lot C). Réservé ADMIN via la règle
 * {@code /api/v1/admin/**} de la sécurité iam ; les mutations (POST/DELETE) sont tracées par
 * le journal d'audit admin. L'upload accepte un {@code multipart/form-data} avec une partie {@code file}.
 */
@RestController
@RequestMapping("/api/v1/admin/media")
public class AdminMediaController {

    private final ManageMediaUseCase useCase;
    private final long maxBytes;

    public AdminMediaController(ManageMediaUseCase useCase, MediaProperties props) {
        this.useCase = useCase;
        this.maxBytes = props.maxUploadBytes();
    }

    @GetMapping
    public Mono<ApiResponse<List<MediaOverrideDto>>> list() {
        return useCase.list().map(MediaOverrideDto::from).collectList().map(ApiResponse::ok);
    }

    @PostMapping(value = "/{*key}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ApiResponse<MediaOverrideDto>> upload(@PathVariable String key,
                                                      @RequestPart("file") FilePart file) {
        String cleanKey = stripLeadingSlash(key);
        // join borne la taille : au-delà, DataBufferLimitException → message métier (422).
        return DataBufferUtils.join(file.content(), (int) Math.min(maxBytes + 1, Integer.MAX_VALUE))
                .map(AdminMediaController::toBytes)
                .flatMap(bytes -> {
                    if (bytes.length > maxBytes) {
                        return Mono.error(tooLarge());
                    }
                    return useCase.upload(cleanKey, bytes);
                })
                .map(MediaOverrideDto::from)
                .map(ApiResponse::ok)
                .onErrorMap(DataBufferLimitException.class, e -> tooLarge());
    }

    @DeleteMapping("/{*key}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> remove(@PathVariable String key) {
        return useCase.remove(stripLeadingSlash(key));
    }

    private static BusinessRuleException tooLarge() {
        return new BusinessRuleException("MEDIA_TOO_LARGE", "Fichier trop volumineux.");
    }

    private static byte[] toBytes(DataBuffer buf) {
        byte[] bytes = new byte[buf.readableByteCount()];
        buf.read(bytes);
        DataBufferUtils.release(buf);
        return bytes;
    }

    private static String stripLeadingSlash(String key) {
        return key != null && key.startsWith("/") ? key.substring(1) : key;
    }
}
