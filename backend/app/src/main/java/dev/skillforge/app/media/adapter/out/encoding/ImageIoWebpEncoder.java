package dev.skillforge.app.media.adapter.out.encoding;

import dev.skillforge.app.media.config.MediaProperties;
import dev.skillforge.app.media.domain.EncodedImage;
import dev.skillforge.app.media.domain.ImageEncoder;
import dev.skillforge.common.error.BusinessRuleException;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.TreeSet;

/**
 * Encodeur WebP basé sur ImageIO + libwebp natif (writer SPI « image/webp »). L'encodage est
 * bloquant/CPU : il s'exécute sur {@link Schedulers#boundedElastic()} pour ne jamais bloquer
 * l'event-loop WebFlux. Variantes = largeurs configurées &lt; largeur d'origine, plus la taille d'origine.
 */
@Component
public class ImageIoWebpEncoder implements ImageEncoder {

    private final MediaProperties props;

    public ImageIoWebpEncoder(MediaProperties props) {
        this.props = props;
    }

    @Override
    public Mono<EncodedImage> toWebpVariants(byte[] source) {
        return Mono.fromCallable(() -> encode(source)).subscribeOn(Schedulers.boundedElastic());
    }

    private EncodedImage encode(byte[] source) throws IOException {
        BufferedImage original = ImageIO.read(new ByteArrayInputStream(source));
        if (original == null) {
            throw new BusinessRuleException("MEDIA_UNREADABLE", "Fichier image illisible ou format non supporté.");
        }
        int ow = original.getWidth();
        int oh = original.getHeight();
        float quality = props.quality() / 100f;

        TreeSet<Integer> widths = new TreeSet<>();
        for (int w : props.widths()) {
            if (w < ow) {
                widths.add(w);
            }
        }
        widths.add(ow);

        List<EncodedImage.Variant> variants = new ArrayList<>(widths.size());
        for (int w : widths) {
            BufferedImage scaled = (w == ow) ? original : resize(original, w);
            variants.add(new EncodedImage.Variant(w, writeWebp(scaled, quality)));
        }
        return new EncodedImage(ow, oh, variants);
    }

    private static BufferedImage resize(BufferedImage src, int targetWidth) {
        int targetHeight = Math.max(1, Math.round((float) src.getHeight() * targetWidth / src.getWidth()));
        int type = src.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        BufferedImage dst = new BufferedImage(targetWidth, targetHeight, type);
        Graphics2D g = dst.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(src, 0, 0, targetWidth, targetHeight, null);
        } finally {
            g.dispose();
        }
        return dst;
    }

    private static byte[] writeWebp(BufferedImage image, float quality) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByMIMEType("image/webp");
        if (!writers.hasNext()) {
            throw new BusinessRuleException("MEDIA_WEBP_UNAVAILABLE", "Encodeur WebP indisponible.");
        }
        ImageWriter writer = writers.next();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(bos)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                String[] types = param.getCompressionTypes();
                if (types != null && types.length > 0) {
                    String chosen = types[0];
                    for (String t : types) {
                        if (t != null && t.toLowerCase().contains("lossy")) {
                            chosen = t;
                            break;
                        }
                    }
                    param.setCompressionType(chosen);
                }
                param.setCompressionQuality(quality);
            }
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
        return bos.toByteArray();
    }
}
