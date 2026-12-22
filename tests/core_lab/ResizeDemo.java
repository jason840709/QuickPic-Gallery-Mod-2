// SPDX-License-Identifier: MIT
import com.alensw.jni.EinkResample;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/** Desktop adapter. Use the repository scaler unchanged, with ARGB rows. */
public final class ResizeDemo {
    private static final int WARMUPS = 2;
    private static final int SAMPLES = 5;

    private static final class Raster implements EinkResample.Rows {
        final BufferedImage image;

        Raster(BufferedImage image) { this.image = image; }
        public int width() { return image.getWidth(); }
        public int height() { return image.getHeight(); }

        public void read(int y, int[] row) {
            image.getRGB(0, y, width(), 1, row, 0, width());
        }

        public void write(int y, int[] row) {
            image.setRGB(0, y, width(), 1, row, 0, width());
        }
    }

    private static BufferedImage pattern() {
        BufferedImage image = new BufferedImage(1440, 960, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                // Slanted line pairs, fine checkerboard and a gradient with varying alpha.
                int pitch = 1 + y / 96;
                int gray = x < 480 ? (((x + y / 3) / pitch) % 2) * 255
                        : x < 960 ? ((x / pitch + y / pitch) % 2) * 255
                        : (x - 960) * 255 / 479;
                int alpha = x < 960 ? 255 : y * 255 / 959;
                image.setRGB(x, y, (alpha << 24) | gray * 0x010101);
            }
        }
        return image;
    }

    private static BufferedImage load(File file) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(file)) {
            if (input == null) throw new IOException("Cannot open image");
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IOException("Expected PNG or JPEG");
            ImageReader reader = readers.next();
            try {
                String type = reader.getFormatName();
                if (!type.equalsIgnoreCase("PNG") && !type.equalsIgnoreCase("JPEG")) {
                    throw new IOException("Expected PNG or JPEG");
                }
                reader.setInput(input);
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (width > 65536 || height > 65536 || (long) width * height > 32000000L) {
                    throw new IOException("Demo limit: 32 megapixels and 65536 pixels per axis");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    private static void compare(Raster source, int limit) throws IOException {
        double factor = Math.min(1.0, (double) limit / Math.max(source.width(), source.height()));
        int w = Math.max(1, (int) Math.round(source.width() * factor));
        int h = Math.max(1, (int) Math.round(source.height() * factor));
        System.out.printf("%dx%d -> %dx%d, %d warm-ups + %d samples per mode%n",
                source.width(), source.height(), w, h, WARMUPS, SAMPLES);
        Raster[] results = new Raster[2];
        long[][] times = new long[2][SAMPLES];
        for (int mode = 0; mode < 2; mode++) {
            results[mode] = new Raster(new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB));
        }
        for (int round = 0; round < WARMUPS + SAMPLES; round++) {
            for (int step = 0; step < 2; step++) {
                int mode = (round + step) % 2;
                long start = System.nanoTime();
                EinkResample.scale(source, results[mode], mode == 1);
                long elapsed = System.nanoTime() - start;
                if (round >= WARMUPS) times[mode][round - WARMUPS] = elapsed;
            }
        }
        String[] names = {"area", "lanczos3"};
        for (int mode = 0; mode < 2; mode++) {
            Arrays.sort(times[mode]);
            System.out.printf(Locale.ROOT, "%s median %.3f ms%n",
                    names[mode], times[mode][SAMPLES / 2] / 1e6);
            if (!ImageIO.write(results[mode].image, "png", new File(names[mode] + ".png"))) {
                throw new IOException("PNG encoder unavailable");
            }
        }
    }

    public static void main(String[] args) {
        try {
            BufferedImage image = args.length == 1 ? pattern() : load(new File(args[1]));
            compare(new Raster(image), Integer.parseInt(args[0]));
        } catch (IOException failure) {
            System.err.println("Image comparison failed: " + failure.getMessage());
            System.exit(1);
        }
    }
}
