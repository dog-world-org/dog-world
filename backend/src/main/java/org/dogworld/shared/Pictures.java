package org.dogworld.shared;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Set;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

/**
 * Makes an uploaded photo safe to keep: it must really be a JPEG or PNG, it is made smaller, and it is
 * drawn again into a fresh JPEG. Nothing from the original file is copied over, so hidden data such as
 * the GPS position a phone adds is gone.
 */
final class Pictures {

    /** A picture after shrinking: JPEG bytes and its size in pixels. */
    record Picture(byte[] jpeg, int width, int height) {
    }

    /** Larger pictures are refused before they are decoded, so a small file cannot fill the memory. */
    static final long MOST_PIXELS = 50_000_000L;

    private static final Set<String> ACCEPTED = Set.of("jpeg", "png");

    private Pictures() {
    }

    /** Throws IllegalArgumentException when the bytes are not a JPEG or PNG picture we can use. */
    static Picture shrink(byte[] upload, int longestSide) throws IOException {
        BufferedImage original = decode(upload);
        double scale = Math.min(1.0, (double) longestSide / Math.max(original.getWidth(), original.getHeight()));
        int width = Math.max(1, (int) Math.round(original.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(original.getHeight() * scale));
        BufferedImage small = draw(original, width, height);
        return new Picture(jpeg(small), width, height);
    }

    private static BufferedImage decode(byte[] upload) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(upload))) {
            var readers = input == null ? null : ImageIO.getImageReaders(input);
            if (readers == null || !readers.hasNext()) {
                throw new IllegalArgumentException("not a picture");
            }
            ImageReader reader = readers.next();
            try {
                if (!ACCEPTED.contains(reader.getFormatName().toLowerCase())) {
                    throw new IllegalArgumentException("not a JPEG or PNG");
                }
                reader.setInput(input, true, true);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > MOST_PIXELS) {
                    throw new IllegalArgumentException("too many pixels");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    /** Halves the picture until it is near the size, then one last smooth step: sharp and still quick. */
    private static BufferedImage draw(BufferedImage source, int width, int height) {
        BufferedImage current = source;
        int w = source.getWidth();
        int h = source.getHeight();
        do {
            w = Math.max(width, w / 2);
            h = Math.max(height, h / 2);
            BufferedImage next = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = next.createGraphics();
            g.setColor(Color.WHITE); // a see-through PNG gets a white background
            g.fillRect(0, 0, w, h);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(current, 0, 0, w, h, null);
            g.dispose();
            current = next;
        } while (w != width || h != height);
        return current;
    }

    private static byte[] jpeg(BufferedImage image) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam settings = writer.getDefaultWriteParam();
        settings.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        settings.setCompressionQuality(0.85f);
        var bytes = new ByteArrayOutputStream();
        try (ImageOutputStream output = ImageIO.createImageOutputStream(bytes)) {
            writer.setOutput(output);
            writer.write(null, new IIOImage(image, null, null), settings);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }
}
