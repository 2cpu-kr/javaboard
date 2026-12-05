package com.javaboard.service.banner;

import com.javaboard.domain.common.ImageType;
import com.javaboard.dto.banner.BannerImageView;
import com.javaboard.dto.banner.BannerRequest;
import com.javaboard.exception.BusinessException;
import com.javaboard.service.storage.LocalFiles;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Banner images on the server's disk ({@code javaboard.banner.upload-dir}). Only PNG, JPEG, GIF and WebP are kept,
 * recognized by their content (never by the uploaded name or type, so an HTML or SVG file cannot pass as an image),
 * up to {@code javaboard.banner.max-image-size}. Each file gets a new random name with its type's extension, which is
 * all the database stores; the site serves it at {@code /banner-images/<name>}.
 */
@Component
public class BannerImageStore {

    public static final String URL_PREFIX = "/banner-images/";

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
            byte[] head = in.readNBytes(ImageType.HEAD_LENGTH);
            var kind = ImageType.of(head).orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "file",
                    "PNG, JPEG, GIF, WebP 이미지만 올릴 수 있습니다."));
            String name = LocalFiles.randomName() + "." + kind.extension();
            LocalFiles.write(file, directory.resolve(name));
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
                ? ImageType.byExtension(imageFile).map(kind -> new StoredImage(path, kind.mediaType()))
                : Optional.empty();
    }

    /** Removes the file once the current transaction commits (at once outside one); a missing file is fine. */
    public void deleteAfterCommit(String imageFile) {
        if (imageFile != null) {
            find(imageFile).ifPresent(image -> LocalFiles.deleteAfterCommit(image.path()));
        }
    }
}
