package com.javaboard.service.storage;

import com.javaboard.domain.common.ImageType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.CRC32;

/**
 * Takes the place a photo was taken out of an uploaded picture, so a post never tells where its writer was: the GPS
 * part of the EXIF data is emptied (the rest stays, so the photo keeps its orientation and camera details) and the
 * XMP packet, which may repeat the place, is dropped. JPEG ({@code APP1}), PNG ({@code eXIf}, {@code iTXt} XMP) and
 * WebP ({@code EXIF}, {@code XMP }) are handled; GIF carries none. The picture data itself is not touched (no
 * re-encoding). A file it cannot read is left as it is.
 */
public final class PhotoLocation {

    private static final Logger log = LoggerFactory.getLogger(PhotoLocation.class);
    private static final byte[] EXIF = "Exif\0\0".getBytes(StandardCharsets.ISO_8859_1);
    private static final byte[] JPEG_XMP = "http://ns.adobe.com/xap/1.0/\0".getBytes(StandardCharsets.ISO_8859_1);
    private static final byte[] JPEG_XMP_EXTENSION = "http://ns.adobe.com/xmp/extension/\0".getBytes(StandardCharsets.ISO_8859_1);
    private static final byte[] PNG_XMP = "XML:com.adobe.xmp\0".getBytes(StandardCharsets.ISO_8859_1);
    private static final int GPS_IFD_TAG = 0x8825;
    private static final int[] TYPE_SIZES = {0, 1, 1, 2, 4, 8, 1, 1, 2, 4, 8, 4, 8, 4};

    private PhotoLocation() {
    }

    /** Removes the place from the picture file, rewriting it only when something was removed. */
    public static void strip(Path file, ImageType type) throws IOException {
        if (type == null || type == ImageType.GIF) {
            return;
        }
        var bytes = Files.readAllBytes(file);
        byte[] result;
        try {
            result = strip(bytes, type);
        } catch (RuntimeException e) {
            log.warn("Could not read the metadata of an uploaded picture: {}", e.toString());
            return;
        }
        if (result != bytes) {
            Files.write(file, result);
        }
    }

    /** The picture without its place; the same array when there was nothing to remove. */
    static byte[] strip(byte[] bytes, ImageType type) {
        return switch (type) {
            case JPEG -> jpeg(bytes);
            case PNG -> png(bytes);
            case WEBP -> webp(bytes);
            case GIF -> bytes;
        };
    }

    private static byte[] jpeg(byte[] in) {
        var out = new ByteArrayOutputStream(in.length);
        out.write(in, 0, 2);
        boolean changed = false;
        int pos = 2;
        while (pos + 4 <= in.length && (in[pos] & 0xFF) == 0xFF) {
            int marker = in[pos + 1] & 0xFF;
            if (marker == 0xDA || marker == 0xD9) {
                break;
            }
            int length = u16(in, pos + 2, false);
            int end = pos + 2 + length;
            if (length < 2 || end > in.length) {
                return in;
            }
            int payload = pos + 4;
            if (marker == 0xE1 && startsWith(in, payload, JPEG_XMP) || marker == 0xE1 && startsWith(in, payload, JPEG_XMP_EXTENSION)) {
                changed = true;
                pos = end;
                continue;
            }
            if (marker == 0xE1 && startsWith(in, payload, EXIF)) {
                var segment = Arrays.copyOfRange(in, pos, end);
                if (emptyGps(segment, 4 + EXIF.length, segment.length)) {
                    changed = true;
                }
                out.write(segment, 0, segment.length);
            } else {
                out.write(in, pos, end - pos);
            }
            pos = end;
        }
        if (!changed) {
            return in;
        }
        out.write(in, pos, in.length - pos);
        return out.toByteArray();
    }

    private static byte[] png(byte[] in) {
        var out = new ByteArrayOutputStream(in.length);
        out.write(in, 0, 8);
        boolean changed = false;
        int pos = 8;
        while (pos + 12 <= in.length) {
            int length = (int) u32(in, pos, false);
            int end = pos + 12 + length;
            if (length < 0 || end > in.length) {
                return in;
            }
            var type = new String(in, pos + 4, 4, StandardCharsets.ISO_8859_1);
            if (type.equals("iTXt") && startsWith(in, pos + 8, PNG_XMP)) {
                changed = true;
            } else if (type.equals("eXIf")) {
                var chunk = Arrays.copyOfRange(in, pos, end);
                if (emptyGps(chunk, 8, 8 + length)) {
                    var crc = new CRC32();
                    crc.update(chunk, 4, 4 + length);
                    put32(chunk, 8 + length, crc.getValue(), false);
                    changed = true;
                }
                out.write(chunk, 0, chunk.length);
            } else {
                out.write(in, pos, end - pos);
            }
            pos = end;
            if (type.equals("IEND")) {
                break;
            }
        }
        if (!changed) {
            return in;
        }
        out.write(in, pos, in.length - pos);
        return out.toByteArray();
    }

    private static byte[] webp(byte[] in) {
        if (in.length < 12) {
            return in;
        }
        var out = new ByteArrayOutputStream(in.length);
        out.write(in, 0, 12);
        boolean changed = false;
        boolean xmpDropped = false;
        int pos = 12;
        while (pos + 8 <= in.length) {
            int size = (int) u32(in, pos + 4, true);
            int end = pos + 8 + size + (size & 1);
            if (size < 0 || pos + 8 + size > in.length) {
                return in;
            }
            end = Math.min(end, in.length);
            var fourcc = new String(in, pos, 4, StandardCharsets.ISO_8859_1);
            if (fourcc.equals("XMP ")) {
                changed = true;
                xmpDropped = true;
            } else if (fourcc.equals("EXIF")) {
                var chunk = Arrays.copyOfRange(in, pos, end);
                int tiff = startsWith(chunk, 8, EXIF) ? 8 + EXIF.length : 8;
                if (emptyGps(chunk, tiff, 8 + size)) {
                    changed = true;
                }
                out.write(chunk, 0, chunk.length);
            } else {
                out.write(in, pos, end - pos);
            }
            pos = end;
        }
        if (!changed) {
            return in;
        }
        out.write(in, pos, in.length - pos);
        var result = out.toByteArray();
        put32(result, 4, result.length - 8L, true);
        if (xmpDropped && result.length > 21 && new String(result, 12, 4, StandardCharsets.ISO_8859_1).equals("VP8X")) {
            result[20] &= (byte) ~0x04;
        }
        return result;
    }

    /**
     * Empties the GPS directory of the TIFF data at {@code start} (up to {@code end}) in place: its values and entries
     * become zeros and it then has no entries. True when there was one.
     */
    static boolean emptyGps(byte[] data, int start, int end) {
        if (end - start < 8) {
            return false;
        }
        boolean little;
        if (data[start] == 'I' && data[start + 1] == 'I') {
            little = true;
        } else if (data[start] == 'M' && data[start + 1] == 'M') {
            little = false;
        } else {
            return false;
        }
        if (u16(data, start + 2, little) != 42) {
            return false;
        }
        long ifd0 = u32(data, start + 4, little);
        int gps = -1;
        if (within(start, end, ifd0, 2)) {
            int at = start + (int) ifd0;
            int count = u16(data, at, little);
            for (int i = 0; i < count && within(start, end, ifd0 + 2 + 12L * i, 12); i++) {
                int entry = at + 2 + 12 * i;
                if (u16(data, entry, little) == GPS_IFD_TAG) {
                    long offset = u32(data, entry + 8, little);
                    if (within(start, end, offset, 2)) {
                        gps = start + (int) offset;
                    }
                }
            }
        }
        if (gps < 0) {
            return false;
        }
        int count = u16(data, gps, little);
        for (int i = 0; i < count && gps + 2 + 12 * (i + 1) <= end; i++) {
            int entry = gps + 2 + 12 * i;
            int type = u16(data, entry + 2, little);
            long size = (type > 0 && type < TYPE_SIZES.length ? TYPE_SIZES[type] : 0) * u32(data, entry + 4, little);
            if (size > 4) {
                long offset = u32(data, entry + 8, little);
                if (within(start, end, offset, size)) {
                    Arrays.fill(data, start + (int) offset, start + (int) (offset + size), (byte) 0);
                }
            }
            Arrays.fill(data, entry, entry + 12, (byte) 0);
        }
        data[gps] = 0;
        data[gps + 1] = 0;
        return true;
    }

    private static boolean within(int start, int end, long offset, long length) {
        return offset >= 0 && length >= 0 && start + offset + length <= end;
    }

    private static boolean startsWith(byte[] data, int at, byte[] prefix) {
        return at >= 0 && at + prefix.length <= data.length
                && Arrays.equals(data, at, at + prefix.length, prefix, 0, prefix.length);
    }

    private static int u16(byte[] data, int at, boolean little) {
        int a = data[at] & 0xFF;
        int b = data[at + 1] & 0xFF;
        return little ? a | b << 8 : a << 8 | b;
    }

    private static long u32(byte[] data, int at, boolean little) {
        long value = 0;
        for (int i = 0; i < 4; i++) {
            int b = data[at + (little ? 3 - i : i)] & 0xFF;
            value = value << 8 | b;
        }
        return value;
    }

    private static void put32(byte[] data, int at, long value, boolean little) {
        for (int i = 0; i < 4; i++) {
            data[at + (little ? i : 3 - i)] = (byte) (value >>> (8 * i));
        }
    }
}
