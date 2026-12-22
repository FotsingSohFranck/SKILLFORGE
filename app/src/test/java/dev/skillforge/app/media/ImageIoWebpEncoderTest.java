package dev.skillforge.app.media;

import dev.skillforge.app.media.adapter.out.encoding.ImageIoWebpEncoder;
import dev.skillforge.app.media.config.MediaProperties;
import dev.skillforge.app.media.domain.EncodedImage;
import dev.skillforge.common.error.BusinessRuleException;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Vérifie l'encodeur WebP (libwebp natif chargé via ImageIO SPI) : génération des variantes,
 * en-tête WebP valide, et rejet d'un fichier non-image. Tourne sur l'hôte (Windows en dev) :
 * confirme que le natif embarqué par usefulness:webp-imageio fonctionne hors conteneur.
 */
class ImageIoWebpEncoderTest {

    private final MediaProperties props = new MediaProperties("./target/media-test", List.of(320, 640), 72, 8_388_608L);
    private final ImageIoWebpEncoder encoder = new ImageIoWebpEncoder(props);

    @Test
    void producesResponsiveWebpVariants() {
        byte[] png = pngImage(800, 600);

        StepVerifier.create(encoder.toWebpVariants(png))
                .assertNext(img -> {
                    assertThat(img.width()).isEqualTo(800);
                    assertThat(img.height()).isEqualTo(600);
                    // widths < 800 (320, 640) + taille d'origine (800) = 3 variantes
                    assertThat(img.variants()).extracting(EncodedImage.Variant::width)
                            .containsExactly(320, 640, 800);
                    for (EncodedImage.Variant v : img.variants()) {
                        assertThat(isWebp(v.webp())).as("variante %dpx est un WebP", v.width()).isTrue();
                        assertThat(v.webp().length).isPositive();
                    }
                })
                .verifyComplete();
    }

    @Test
    void rejectsNonImageBytes() {
        StepVerifier.create(encoder.toWebpVariants("ceci n'est pas une image".getBytes()))
                .expectError(BusinessRuleException.class)
                .verify();
    }

    /** En-tête d'un conteneur WebP : "RIFF"...."WEBP". */
    private static boolean isWebp(byte[] b) {
        return b.length >= 12
                && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
    }

    private static byte[] pngImage(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(90, 120, 200));
        g.fillRect(0, 0, w, h);
        g.setColor(Color.WHITE);
        g.fillOval(w / 4, h / 4, w / 2, h / 2);
        g.dispose();
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            ImageIO.write(img, "png", bos);
            return bos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
