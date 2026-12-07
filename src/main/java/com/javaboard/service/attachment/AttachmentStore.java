package com.javaboard.service.attachment;

import com.javaboard.domain.attachment.StoredFile;
import com.javaboard.domain.common.ImageType;
import com.javaboard.service.storage.LocalFiles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Attachment files on the server's disk ({@code javaboard.attachment.upload-dir}, never under the web folders, so no
 * URL reaches them; only the application sends them after checking permissions). Each file gets a random name without
 * extension in a folder named by its first two characters. Images are recognized by their content ({@link ImageType});
 * PNG, JPEG and GIF wider than the board's width (and at most {@value #MAX_PIXELS} pixels, so a tiny file cannot blow up
 * into a huge picture) get a smaller copy ({@code <name>-t}, JPEG, or PNG when transparent). WebP is shown as uploaded.
 */
@Component
public class AttachmentStore {

    static final long MAX_PIXELS = 40_000_000L;
    private static final Pattern STORED_NAME = Pattern.compile("^[0-9a-f]{32}(-t)?$");
    private static final Logger log = LoggerFactory.getLogger(AttachmentStore.class);

    private final Path directory;

    public AttachmentStore(@Value("${javaboard.attachment.upload-dir:./data/attachments}") Path directory) {
        this.directory = directory.toAbsolutePath().normalize();
    }

    /** The image type of an upload, by its content; empty for anything else. */
    public static Optional<ImageType> imageType(MultipartFile file) throws IOException {
        try (InputStream in = file.getInputStream()) {
            return ImageType.of(in.readNBytes(ImageType.HEAD_LENGTH));
        }
    }

    /**
     * Writes an upload under a new name, with a smaller copy of an image wider than {@code maxWidth}. The caller has
     * checked its size and type; {@code originalName} is the cleaned name it is downloaded as.
     */
    public StoredFile store(MultipartFile file, String originalName, int maxWidth) throws IOException {
        var name = LocalFiles.randomName();
        var target = path(name);
        LocalFiles.write(file, target);
        try {
            var type = imageType(file).orElse(null);
            Dimension size = type == null ? null : dimensions(target).orElse(null);
            String thumbnail = null;
            if (size != null && size.width > maxWidth && (long) size.width * size.height <= MAX_PIXELS) {
                thumbnail = thumbnail(target, name + "-t", maxWidth);
            }
            return new StoredFile(name, originalName, Files.size(target), type,
                    size == null ? null : size.width, size == null ? null : size.height, thumbnail);
        } catch (IOException | RuntimeException e) {
            LocalFiles.delete(target);
            throw e;
        }
    }

    /** Where a stored file is; empty for a name the store never gives or a missing file. */
    public Optional<Path> find(String storedName) {
        if (storedName == null || !STORED_NAME.matcher(storedName).matches()) {
            return Optional.empty();
        }
        var path = path(storedName);
        return Files.isRegularFile(path) ? Optional.of(path) : Optional.empty();
    }

    /**
     * A copy of a stored file and its smaller copy under new names, for a copied post (removed again if the
     * transaction rolls back); empty when the file is missing.
     */
    public Optional<StoredFile> duplicate(StoredFile file) throws IOException {
        var source = find(file.storedName());
        if (source.isEmpty()) {
            log.warn("Not copying missing file {}", file.storedName());
            return Optional.empty();
        }
        var name = copy(source.get());
        var thumbnail = file.thumbnailName() == null ? Optional.<Path>empty() : find(file.thumbnailName());
        return Optional.of(new StoredFile(name, file.originalName(), file.size(), file.imageType(), file.width(),
                file.height(), thumbnail.isEmpty() ? null : copy(thumbnail.get())));
    }

    private String copy(Path source) throws IOException {
        var name = LocalFiles.randomName();
        var target = path(name);
        Files.createDirectories(target.getParent());
        Files.copy(source, target);
        LocalFiles.deleteOnRollback(target);
        return name;
    }

    /** The paths of a file and its smaller copy, for deleting them. */
    public Path[] paths(String storedName, String thumbnailName) {
        return thumbnailName == null ? new Path[] {path(storedName)} : new Path[] {path(storedName), path(thumbnailName)};
    }

    /** The image type a stored file starts with (smaller copies are JPEG or PNG). */
    public static Optional<ImageType> imageType(Path path) throws IOException {
        try (InputStream in = Files.newInputStream(path)) {
            return ImageType.of(in.readNBytes(ImageType.HEAD_LENGTH));
        }
    }

    private Path path(String storedName) {
        return directory.resolve(storedName.substring(0, 2)).resolve(storedName);
    }

    /** The picture's size read from its header without decoding it (WebP from its own header); empty when unknown. */
    private static Optional<Dimension> dimensions(Path path) {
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

    /** Writes a copy {@code width} pixels wide; null when the picture cannot be decoded (it is then shown as it is). */
    private String thumbnail(Path source, String name, int width) {
        try {
            BufferedImage image = ImageIO.read(source.toFile());
            if (image == null) {
                return null;
            }
            boolean transparent = image.getColorModel().hasAlpha();
            int height = Math.max(1, (int) Math.round((double) image.getHeight() * width / image.getWidth()));
            var scaled = scale(image, width, height, transparent);
            var target = path(name);
            if (!ImageIO.write(scaled, transparent ? "png" : "jpg", target.toFile())) {
                LocalFiles.delete(target);
                return null;
            }
            return name;
        } catch (IOException | RuntimeException e) {
            log.warn("Could not make a smaller copy of an image: {}", e.toString());
            LocalFiles.delete(path(name));
            return null;
        }
    }

    /** Halves the picture until close to the width, then draws it at the size, for a smooth result. */
    private static BufferedImage scale(BufferedImage image, int width, int height, boolean transparent) {
        var current = image;
        while (current.getWidth() / 2 >= width) {
            current = draw(current, current.getWidth() / 2, Math.max(1, current.getHeight() / 2), transparent);
        }
        return draw(current, width, height, transparent);
    }

    private static BufferedImage draw(BufferedImage image, int width, int height, boolean transparent) {
        var result = new BufferedImage(width, height, transparent ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = result.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            if (!transparent) {
                graphics.setColor(Color.WHITE);
                graphics.fillRect(0, 0, width, height);
            }
            graphics.drawImage(image, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return result;
    }
}
