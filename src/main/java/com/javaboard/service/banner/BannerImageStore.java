package com.javaboard.service.banner;

import com.javaboard.dto.banner.BannerImageView;
import com.javaboard.dto.banner.BannerRequest;
import com.javaboard.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

/**
 * Banner images on the server's disk ({@code javaboard.banner.upload-dir}). Only PNG, JPEG, GIF and WebP are kept,
 * recognized by their content (never by the uploaded name or type, so an HTML or SVG file cannot pass as an image),
 * up to {@code javaboard.banner.max-image-size}. Each file gets a new random name with its type's extension, which is
 * all the database stores; the site serves it at {@code /banner-images/<name>}.
 */
@Component
public class BannerImageStore {

    public static final String URL_PREFIX = "/banner-images/";
    private static final Logger log = LoggerFactory.getLogger(BannerImageStore.class);

    /** A kind of image the store keeps: its extension, media type and how its content starts. */
    private enum ImageKind {
        PNG("png", MediaType.IMAGE_PNG_VALUE),
        JPEG("jpg", MediaType.IMAGE_JPEG_VALUE),
        GIF("gif", MediaType.IMAGE_GIF_VALUE),
        WEBP("webp", "image/webp");

        final String extension;
        final String mediaType;

        ImageKind(String extension, String mediaType) {
            this.extension = extension;
            this.mediaType = mediaType;
        }

        static Optional<ImageKind> of(byte[] head) {
            if (startsWith(head, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
                return Optional.of(PNG);
            }
            if (startsWith(head, 0, 0xFF, 0xD8, 0xFF)) {
                return Optional.of(JPEG);
            }
            if (startsWith(head, 0, 'G', 'I', 'F', '8') && head.length > 5 && (head[4] == '7' || head[4] == '9') && head[5] == 'a') {
                return Optional.of(GIF);
            }
            if (startsWith(head, 0, 'R', 'I', 'F', 'F') && startsWith(head, 8, 'W', 'E', 'B', 'P')) {
                return Optional.of(WEBP);
            }
            return Optional.empty();
        }

        static Optional<ImageKind> byExtension(String name) {
            return Arrays.stream(values()).filter(kind -> name.endsWith("." + kind.extension)).findFirst();
        }

        private static boolean startsWith(byte[] bytes, int offset, int... expected) {
            if (bytes.length < offset + expected.length) {
                return false;
            }
            for (int i = 0; i < expected.length; i++) {
                if ((bytes[offset + i] & 0xFF) != expected[i]) {
                    return false;
                }
            }
            return true;
        }
    }

    /** A stored image as read back: where it is and its media type. */
    public record StoredImage(Path path, String mediaType) {
    }

    private final Path directory;
    private final long maxBytes;

    public BannerImageStore(@Value("${javaboard.banner.upload-dir:./data/banners}") Path directory,
                            @Value("${javaboard.banner.max-image-size:2MB}") DataSize maxSize) {
        this.directory = directory.toAbsolutePath().normalize();
        this.maxBytes = maxSize.toBytes();
    }

    public static String url(String imageFile) {
        return imageFile == null ? null : URL_PREFIX + imageFile;
    }

    /** Keeps an uploaded image under a new name. */
    public BannerImageView store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "file", "이미지 파일을 고르세요.");
        }
        if (file.getSize() > maxBytes) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "file",
                    "이미지는 " + DataSize.ofBytes(maxBytes).toKilobytes() + "KB 이하여야 합니다.");
        }
        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(12);
            var kind = ImageKind.of(head).orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "file",
                    "PNG, JPEG, GIF, WebP 이미지만 올릴 수 있습니다."));
            Files.createDirectories(directory);
            String name = HexFormat.of().formatHex(uuidBytes()) + "." + kind.extension;
            Path temporary = Files.createTempFile(directory, "upload-", ".part");
            try {
                file.transferTo(temporary);
                Files.move(temporary, directory.resolve(name), StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(temporary);
            }
            return new BannerImageView(name, url(name));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not store a banner image", exception);
        }
    }

    public boolean exists(String imageFile) {
        return find(imageFile).isPresent();
    }

    /** The stored image with this name, if the name is one the store gives and the file is there. */
    public Optional<StoredImage> find(String imageFile) {
        if (imageFile == null || !imageFile.matches(BannerRequest.IMAGE_FILE)) {
            return Optional.empty();
        }
        Path path = directory.resolve(imageFile);
        return Files.isRegularFile(path)
                ? ImageKind.byExtension(imageFile).map(kind -> new StoredImage(path, kind.mediaType))
                : Optional.empty();
    }

    /** Removes the file once the current transaction commits (at once outside one); a missing file is fine. */
    public void deleteAfterCommit(String imageFile) {
        if (imageFile == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    delete(imageFile);
                }
            });
        } else {
            delete(imageFile);
        }
    }

    private void delete(String imageFile) {
        find(imageFile).ifPresent(image -> {
            try {
                Files.deleteIfExists(image.path());
            } catch (IOException exception) {
                log.warn("Could not delete banner image {}: {}", imageFile, exception.toString());
            }
        });
    }

    private static byte[] uuidBytes() {
        var uuid = UUID.randomUUID();
        var bytes = new byte[16];
        for (int i = 0; i < 8; i++) {
            bytes[i] = (byte) (uuid.getMostSignificantBits() >>> (56 - 8 * i));
            bytes[8 + i] = (byte) (uuid.getLeastSignificantBits() >>> (56 - 8 * i));
        }
        return bytes;
    }
}
