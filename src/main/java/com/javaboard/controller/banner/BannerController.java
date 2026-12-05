package com.javaboard.controller.banner;

import com.javaboard.service.banner.BannerImageStore;
import com.javaboard.service.banner.SiteBanners;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.Duration;

/**
 * What site visitors reach of banners, open to everyone: a click goes through {@code /banners/{id}/click} (counted,
 * then sent to the banner's own stored link, never to an address from the request) and images are served from the
 * upload folder. An image's name never changes, so browsers and proxies may keep it for a year.
 */
@Hidden
@RestController
public class BannerController {

    private final SiteBanners banners;
    private final BannerImageStore images;

    public BannerController(SiteBanners banners, BannerImageStore images) {
        this.banners = banners;
        this.images = images;
    }

    @GetMapping("/banners/{id}/click")
    public ResponseEntity<Void> click(@PathVariable Long id) {
        return banners.click(id)
                .map(link -> ResponseEntity.status(HttpStatus.FOUND).location(URI.create(link))
                        .cacheControl(CacheControl.noStore()).<Void>build())
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping(BannerImageStore.URL_PREFIX + "{name}")
    public ResponseEntity<Resource> image(@PathVariable String name) {
        return images.find(name)
                .map(image -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(image.mediaType()))
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                        .<Resource>body(new FileSystemResource(image.path())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
