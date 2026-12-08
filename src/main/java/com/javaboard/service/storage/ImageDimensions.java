package com.javaboard.service.storage;

import com.javaboard.domain.common.ImageType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import java.awt.Dimension;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/** A stored picture's width and height (attachments, popup images). */
public final class ImageDimensions {

    private static final Logger log = LoggerFactory.getLogger(ImageDimensions.class);

    private ImageDimensions() {
    }

    /** The picture's size read from its header without decoding it (WebP from its own header); empty when unknown. */
    public static Optional<Dimension> of(Path path) {
        try (InputStream in = Files.newInputStream(path)) {
            var webp = ImageType.webpSize(in.readNBytes(ImageType.WEBP_HEAD_LENGTH));
            if (webp.isPresent()) {
                return webp.filter(size -> size[0] > 0 && size[1] > 0).map(size -> new Dimension(size[0], size[1]));
            }
        } catch (IOException e) {
            return Optional.empty();
        }
        try (var input = ImageIO.createImageInputStream(path.toFile())) {
            var readers = input == null ? null : ImageIO.getImageReaders(input);
            if (readers == null || !readers.hasNext()) {
                return Optional.empty();
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                return Optional.of(new Dimension(reader.getWidth(0), reader.getHeight(0)));
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            log.debug("Could not read an image's size: {}", e.toString());
            return Optional.empty();
        }
    }
}
