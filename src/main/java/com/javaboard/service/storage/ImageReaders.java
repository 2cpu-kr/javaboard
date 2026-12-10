package com.javaboard.service.storage;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

/** Reads stored pictures with an {@link ImageReader} (sizes from the header, smaller decoding for copies). */
public final class ImageReaders {

    /** What to read with an open reader. */
    @FunctionalInterface
    public interface ReaderWork<T> {
        T read(ImageReader reader) throws IOException;
    }

    private ImageReaders() {
    }

    /** Runs {@code work} with a reader for the picture; empty when no reader knows its format. */
    public static <T> Optional<T> withReader(Path path, ReaderWork<T> work) throws IOException {
        try (var input = ImageIO.createImageInputStream(path.toFile())) {
            var readers = input == null ? null : ImageIO.getImageReaders(input);
            if (readers == null || !readers.hasNext()) {
                return Optional.empty();
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                return Optional.ofNullable(work.read(reader));
            } finally {
                reader.dispose();
            }
        }
    }

    /**
     * Decodes the picture at about twice {@code width} or more, skipping rows and columns while reading (subsampling),
     * so a large photo is never decoded whole to make a small copy; empty when it cannot be read.
     */
    public static Optional<BufferedImage> readScaled(Path path, int width) throws IOException {
        return withReader(path, reader -> {
            int step = Math.max(1, reader.getWidth(0) / (Math.max(1, width) * 2));
            var param = reader.getDefaultReadParam();
            param.setSourceSubsampling(step, step, 0, 0);
            return reader.read(0, param);
        });
    }
}
