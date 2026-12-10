package com.javaboard.service.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/** A large picture is decoded smaller for a small copy, never smaller than twice the copy's width. */
class ImageReadersTest {

    @Test
    void decodesALargePictureAtAboutTwiceTheWidth(@TempDir Path directory) throws Exception {
        var path = directory.resolve("large.jpg");
        ImageIO.write(new BufferedImage(2000, 1000, BufferedImage.TYPE_INT_RGB), "jpg", path.toFile());

        var image = ImageReaders.readScaled(path, 200).orElseThrow();
        assertThat(image.getWidth()).isBetween(400, 799);
        assertThat(image.getHeight()).isBetween(200, 399);
        // Narrower than twice the width: decoded whole.
        assertThat(ImageReaders.readScaled(path, 1500).orElseThrow().getWidth()).isEqualTo(2000);
    }

    @Test
    void nothingForAFileThatIsNoPicture(@TempDir Path directory) throws Exception {
        var path = Files.writeString(directory.resolve("text"), "not a picture");
        assertThat(ImageReaders.readScaled(path, 200)).isEmpty();
    }
}
