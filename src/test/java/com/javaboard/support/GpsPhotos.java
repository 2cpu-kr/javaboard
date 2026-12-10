package com.javaboard.support;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/** Test pictures that carry the place they were taken (EXIF GPS, XMP), and a byte search to check it is gone. */
public final class GpsPhotos {

    private GpsPhotos() {
    }

    public static final byte[] LATITUDE = {0, 0, 0, 37, 0, 0, 0, 1, 0, 0, 0, 33, 0, 0, 0, 1, 0, 0, 4, (byte) 0xD2, 0, 0, 0, 100};

    /** TIFF data with an orientation and a GPS directory holding a latitude (big-endian). */
    public static byte[] tiff() {
        var buffer = ByteBuffer.allocate(92).order(ByteOrder.BIG_ENDIAN);
        buffer.put((byte) 'M').put((byte) 'M').putShort((short) 42).putInt(8);
        buffer.putShort((short) 2);
        buffer.putShort((short) 0x0112).putShort((short) 3).putInt(1).putShort((short) 6).putShort((short) 0);
        buffer.putShort((short) 0x8825).putShort((short) 4).putInt(1).putInt(38);
        buffer.putInt(0);
        buffer.putShort((short) 2);
        buffer.putShort((short) 1).putShort((short) 2).putInt(2).put(new byte[] {'N', 0, 0, 0});
        buffer.putShort((short) 2).putShort((short) 5).putInt(3).putInt(68);
        buffer.putInt(0);
        buffer.put(LATITUDE);
        return buffer.array();
    }

    public static byte[] encoded(String format) throws Exception {
        var image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
        image.setRGB(1, 1, 0xFF0000);
        var out = new ByteArrayOutputStream();
        assertThat(ImageIO.write(image, format, out)).isTrue();
        return out.toByteArray();
    }

    public static byte[] segment(int marker, byte[]... parts) {
        var body = new ByteArrayOutputStream();
        for (var part : parts) {
            body.writeBytes(part);
        }
        var out = new ByteArrayOutputStream();
        out.write(0xFF);
        out.write(marker);
        int length = body.size() + 2;
        out.write(length >> 8);
        out.write(length & 0xFF);
        out.writeBytes(body.toByteArray());
        return out.toByteArray();
    }

    /** An 8×8 JPEG with EXIF (orientation and a GPS latitude) and an XMP packet naming the place. */
    public static byte[] jpegWithGps() throws Exception {
        var plain = encoded("jpg");
        var jpeg = new ByteArrayOutputStream();
        jpeg.write(plain, 0, 2);
        jpeg.writeBytes(segment(0xE1, "Exif\0\0".getBytes(StandardCharsets.ISO_8859_1), tiff()));
        jpeg.writeBytes(segment(0xE1, "http://ns.adobe.com/xap/1.0/\0".getBytes(StandardCharsets.ISO_8859_1),
                "<x:xmpmeta exif:GPSLatitude=\"37,33N\"/>".getBytes(StandardCharsets.UTF_8)));
        jpeg.write(plain, 2, plain.length - 2);
        return jpeg.toByteArray();
    }

    public static int indexOf(byte[] data, byte[] part) {
        outer:
        for (int i = 0; i + part.length <= data.length; i++) {
            for (int j = 0; j < part.length; j++) {
                if (data[i + j] != part[j]) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }
}
