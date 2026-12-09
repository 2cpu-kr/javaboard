package com.javaboard.config.custom;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * The site's own screens, kept apart from the shipped ones ({@code JAVABOARD_CUSTOM_DIR}, default {@code ./custom}):
 * a file at {@code custom/templates/<path>} or {@code custom/static/site-ui/<path>} is used instead of the shipped file
 * of the same path (or added, when there is none), so updating javaboard never touches it and every file not copied
 * keeps getting the shipped improvements. Admin screens ({@value #PROTECTED} and the shared fragments they include,
 * {@link ProtectedTemplates}) are never taken from here.
 * {@code custom/static/site-ui/custom.css} and {@code custom.js}, when present, load on every site page after the
 * shipped ones. The folder is read at startup (restart after changing it); the startup log lists what it overrides.
 */
@Component
public class CustomFiles {

    /** Template and static paths under this prefix always come from the shipped files. */
    public static final String PROTECTED = "admin/";
    static final String SITE_ASSETS = "site-ui";
    static final String STYLE = "custom.css";
    static final String SCRIPT = "custom.js";
    private static final Logger log = LoggerFactory.getLogger(CustomFiles.class);

    private final Path root;
    private final ProtectedTemplates protectedTemplates = new ProtectedTemplates();
    private final boolean style;
    private final boolean script;

    public CustomFiles(@Value("${javaboard.custom.dir:./custom}") String dir) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        this.style = Files.isRegularFile(siteAssets().resolve(STYLE));
        this.script = Files.isRegularFile(siteAssets().resolve(SCRIPT));
    }

    public Path root() {
        return root;
    }

    public Path templates() {
        return root.resolve("templates");
    }

    public Path siteAssets() {
        return root.resolve("static").resolve(SITE_ASSETS);
    }

    /** Whether this template always comes from the shipped files (an admin template or a fragment admin pages use). */
    public boolean isProtected(String template) {
        return protectedTemplates.covers(template);
    }

    /** Whether this {@code /site-ui/} file (path below it) always comes from the shipped files (an admin screen loads it). */
    public boolean isProtectedAsset(String path) {
        return protectedTemplates.coversAsset(path);
    }

    /** Whether {@code custom/static/site-ui/custom.css} is there (for the page head). */
    public boolean hasStyle() {
        return style;
    }

    /** Whether {@code custom/static/site-ui/custom.js} is there (for the page head). */
    public boolean hasScript() {
        return script;
    }

    /** Template names (without {@code .html}) under {@code custom/templates}, admin ones included. */
    List<String> templateNames() {
        return files(templates()).stream().filter(name -> name.endsWith(".html"))
                .map(name -> name.substring(0, name.length() - ".html".length())).toList();
    }

    @EventListener(ApplicationReadyEvent.class)
    void report() {
        if (!Files.isDirectory(root)) {
            log.info("Custom screens: none ({} does not exist)", root);
            return;
        }
        var templates = templateNames();
        var assets = files(siteAssets());
        log.info("Custom screens from {}: {} template(s), {} site file(s)", root,
                templates.stream().filter(name -> !isProtected(name)).count(), assets.size());
        for (var name : templates) {
            if (isProtected(name)) {
                log.warn("Custom template {}.html is ignored: admin screens and the fragments they share ({}) always use the shipped files",
                        name, protectedTemplates.shared());
            } else {
                log.info("  template {}.html ({})", name,
                        new ClassPathResource("templates/" + name + ".html").exists() ? "overrides the shipped file" : "added");
            }
        }
        for (var name : assets) {
            if (isProtectedAsset(name)) {
                log.warn("Custom file /{}/{} is ignored: admin screens load it ({} always use the shipped files)",
                        SITE_ASSETS, name, protectedTemplates.assets());
                continue;
            }
            log.info("  /{}/{} ({})", SITE_ASSETS, name,
                    new ClassPathResource("static/" + SITE_ASSETS + "/" + name).exists() ? "overrides the shipped file" : "added");
        }
        if (Files.isDirectory(root.resolve("static").resolve("admin"))) {
            log.warn("Custom static files under {} are ignored: admin screens always use the shipped files",
                    root.resolve("static").resolve("admin"));
        }
    }

    /** Files under {@code dir} as relative paths with {@code /}, sorted; empty when it does not exist. */
    private static List<String> files(Path dir) {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            return walk.filter(Files::isRegularFile)
                    .map(path -> dir.relativize(path).toString().replace('\\', '/'))
                    .sorted().toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
