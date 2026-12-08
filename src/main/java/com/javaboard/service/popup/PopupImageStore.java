package com.javaboard.service.popup;

import com.javaboard.dto.popup.PopupImageView;
import com.javaboard.service.storage.PublicImageStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;

/**
 * Popup images ({@link PublicImageStore}: backgrounds and editor images), kept in the banner image folder
 * ({@code javaboard.banner.upload-dir}, so no folder of its own to set up) up to {@code javaboard.banner.max-image-size},
 * served at {@code /popup-images/<name>}.
 */
@Component
public class PopupImageStore extends PublicImageStore {

    public static final String URL_PREFIX = "/popup-images/";

    public PopupImageStore(@Value("${javaboard.banner.upload-dir:./data/banners}") Path directory,
                           @Value("${javaboard.banner.max-image-size:2MB}") DataSize maxSize) {
        super(directory, maxSize, URL_PREFIX);
    }

    public static String url(String imageFile) {
        return imageFile == null ? null : URL_PREFIX + imageFile;
    }

    /** Keeps an uploaded background image under a new name. */
    public PopupImageView upload(MultipartFile file) {
        String name = store(file);
        return new PopupImageView(name, url(name));
    }
}
