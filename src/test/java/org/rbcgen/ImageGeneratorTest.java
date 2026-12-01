package org.rbcgen;

import org.rbcgen.entity.Canvas;
import org.rbcgen.entity.Shape;
import org.rbcgen.io.ImageWriter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageGeneratorTest {
    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;

    private static Canvas generate(ImageGenerator generator, boolean noise) {
        return generator.generate(WIDTH, HEIGHT, 10, 1, 150, 600, noise);
    }

    private static byte[] pixels(Canvas canvas) {
        return ((DataBufferByte) canvas.generateImage().getRaster().getDataBuffer()).getData();
    }

    @Test
    void sameSeedGivesSameImages() {
        ImageGenerator a = new ImageGenerator(7);
        ImageGenerator b = new ImageGenerator(7);
        for (int i = 0; i < 3; i++) {
            assertArrayEquals(pixels(generate(a, false)), pixels(generate(b, false)));
        }
    }

    @Test
    void differentSeedsGiveDifferentImages() {
        Canvas a = generate(new ImageGenerator(1), false);
        Canvas b = generate(new ImageGenerator(2), false);
        assertFalse(java.util.Arrays.equals(pixels(a), pixels(b)));
    }

    @Test
    void numberOfOvalsIsInRange() {
        ImageGenerator generator = new ImageGenerator(42);
        for (int i = 0; i < 50; i++) {
            Canvas canvas = generate(generator, false);
            int ovals = canvas.countShapes(Shape.ShapeType.OVAL);
            assertTrue(ovals >= 150 && ovals <= 600, "ovals: " + ovals);
            assertEquals(0, canvas.countShapes(Shape.ShapeType.RECTANGLE));
            assertEquals(ovals, canvas.getShapes().size());
        }
    }

    @Test
    void shapesStayInsideAndDoNotOverlap() {
        ImageGenerator generator = new ImageGenerator(3);
        for (boolean noise : new boolean[]{false, true}) {
            List<Shape> shapes = generate(generator, noise).getShapes();
            for (int i = 0; i < shapes.size(); i++) {
                Shape s = shapes.get(i);
                double r = s.getMaxRadius() + Canvas.BORDER_MARGIN;
                assertTrue(s.getCenterX() - r >= 0 && s.getCenterX() + r <= WIDTH, "x of shape " + i);
                assertTrue(s.getCenterY() - r >= 0 && s.getCenterY() + r <= HEIGHT, "y of shape " + i);
                for (int j = 0; j < i; j++) {
                    assertFalse(s.mayCollideWith(shapes.get(j)), "shapes " + i + " and " + j);
                }
            }
        }
    }

    @Test
    void borderOfImageStaysBlack() {
        BufferedImage image = generate(new ImageGenerator(5), true).generateImage();
        for (int x = 0; x < WIDTH; x++) {
            assertEquals(0, image.getRaster().getSample(x, 0, 0));
            assertEquals(0, image.getRaster().getSample(x, HEIGHT - 1, 0));
        }
        for (int y = 0; y < HEIGHT; y++) {
            assertEquals(0, image.getRaster().getSample(0, y, 0));
            assertEquals(0, image.getRaster().getSample(WIDTH - 1, y, 0));
        }
    }

    @Test
    void crowdedImageGetsFewerShapes() {
        Canvas canvas = new ImageGenerator(1).generate(100, 100, 10, 0, 500, 500, false);
        int ovals = canvas.countShapes(Shape.ShapeType.OVAL);
        assertTrue(ovals > 0 && ovals < 25, "ovals: " + ovals);
    }

    @Test
    void zeroVariationIsAllowed() {
        Canvas canvas = new ImageGenerator(1).generate(200, 200, 10, 0, 5, 5, true);
        assertEquals(5, canvas.getShapes().size());
    }

    @Test
    void fileNameCarriesLabels(@TempDir Path dir) throws IOException {
        Canvas canvas = new ImageGenerator(1).generate(200, 200, 5, 1, 20, 20, false);
        assertEquals("O20_R0_G0_s1-00000.png", ImageWriter.fileName(canvas, "s1-00000"));
        Path file = new ImageWriter(dir.resolve("sub")).write(canvas, "s1-00000");
        assertTrue(Files.size(file) > 0);
        BufferedImage read = javax.imageio.ImageIO.read(file.toFile());
        assertEquals(200, read.getWidth());
        assertEquals(BufferedImage.TYPE_BYTE_GRAY, read.getType());
    }

    @Test
    void commandLineWritesRequestedNumberOfImages(@TempDir Path dir) throws IOException {
        int exit = new picocli.CommandLine(new CommandLineRunner())
                .execute("-o", dir.toString(), "-n", "3", "-iw", "100", "-ih", "80", "-r", "5", "-s", "9");
        assertEquals(0, exit);
        try (var files = Files.list(dir)) {
            assertEquals(3, files.filter(f -> f.getFileName().toString().matches("O\\d+_R0_G0_s9-\\d{5}\\.png")).count());
        }
        assertEquals(2, new picocli.CommandLine(new CommandLineRunner()).execute("-mi", "10", "-m", "5"));
    }

    @Test
    void exerciseDataReplacesOldImages(@TempDir Path dir) throws IOException {
        Path data = dir.resolve("data");
        Files.createDirectories(data);
        Path stale = Files.createFile(data.resolve("O1_R0_G0_old-00000.png"));
        ExerciseData.generate(data, 2, ExerciseData.DATA_SEED);
        assertFalse(Files.exists(stale));
        try (var files = Files.list(data)) {
            assertEquals(2, files.count());
        }
    }

    @Test
    void exerciseDataIsReproducible(@TempDir Path dir) throws IOException {
        Path a = dir.resolve("a").resolve("test");
        Path b = dir.resolve("b").resolve("test");
        ExerciseData.generate(a, 2, ExerciseData.TEST_SEED);
        ExerciseData.generate(b, 2, ExerciseData.TEST_SEED);
        try (var files = Files.list(a)) {
            for (Path file : (Iterable<Path>) files::iterator) {
                assertArrayEquals(Files.readAllBytes(file), Files.readAllBytes(b.resolve(file.getFileName())));
            }
        }
        // Guards the published data set: this label must never change.
        assertTrue(Files.exists(a.resolve("O276_R0_G0_s1932-00000.png")));

        Path zipA = ExerciseData.zip(a);
        assertEquals(dir.resolve("a").resolve("test.zip"), zipA);
        assertArrayEquals(Files.readAllBytes(zipA), Files.readAllBytes(ExerciseData.zip(b)));
        try (var zip = new java.util.zip.ZipFile(zipA.toFile())) {
            assertEquals(2, zip.size());
            assertTrue(zip.getEntry("test/O276_R0_G0_s1932-00000.png") != null);
        }
    }

    @Test
    void granulocytesAreAddedButNotCountedAsOvals() {
        ImageGenerator generator = new ImageGenerator(11);
        generator.setGranulocytes(2, 12);
        for (int i = 0; i < 20; i++) {
            Canvas canvas = generate(generator, false);
            int granulocytes = canvas.countShapes(Shape.ShapeType.GRANULOCYTE);
            int ovals = canvas.countShapes(Shape.ShapeType.OVAL);
            assertTrue(granulocytes >= 2 && granulocytes <= 12, "granulocytes: " + granulocytes);
            assertTrue(ovals >= 150 && ovals <= 600, "ovals: " + ovals);
            assertEquals(ovals + granulocytes, canvas.getShapes().size());
        }
    }

    @Test
    void blurVariesPerImageKeepsBrightnessAndSoftensEdges() {
        ImageGenerator generator = new ImageGenerator(4);
        generator.setLineWidth(2f);
        generator.setBlur(0.8, 1.6);
        Canvas canvas = generator.generate(200, 200, 10, 1, 20, 20, false);
        double sigma = canvas.getBlurSigma();
        assertTrue(sigma >= 0.8 && sigma <= 1.6, "sigma: " + sigma);
        assertTrue(sigma != generator.generate(200, 200, 10, 1, 20, 20, false).getBlurSigma());

        java.awt.image.Raster blurred = canvas.generateImage().getRaster();
        canvas.setBlurSigma(0);
        java.awt.image.Raster sharp = canvas.generateImage().getRaster();
        long sharpSum = 0;
        long blurredSum = 0;
        int sharpMax = 0;
        int blurredMax = 0;
        for (int y = 0; y < 200; y++) {
            for (int x = 0; x < 200; x++) {
                sharpSum += sharp.getSample(x, y, 0);
                blurredSum += blurred.getSample(x, y, 0);
                sharpMax = Math.max(sharpMax, sharp.getSample(x, y, 0));
                blurredMax = Math.max(blurredMax, blurred.getSample(x, y, 0));
            }
        }
        assertEquals(1.0, (double) blurredSum / sharpSum, 0.01);
        assertTrue(blurredMax < sharpMax);
    }

    @Test
    void brightnessVariesPerImageAndScalesPixels() {
        ImageGenerator generator = new ImageGenerator(4);
        generator.setBrightness(0.5, 1.0);
        Canvas canvas = generator.generate(200, 200, 10, 1, 20, 20, false);
        double brightness = canvas.getBrightness();
        assertTrue(brightness >= 0.5 && brightness <= 1.0, "brightness: " + brightness);
        assertTrue(brightness != generator.generate(200, 200, 10, 1, 20, 20, false).getBrightness());

        java.awt.image.Raster dark = canvas.generateImage().getRaster();
        canvas.setBrightness(1);
        java.awt.image.Raster bright = canvas.generateImage().getRaster();
        int darkMax = 0;
        int brightMax = 0;
        for (int y = 0; y < 200; y++) {
            for (int x = 0; x < 200; x++) {
                darkMax = Math.max(darkMax, dark.getSample(x, y, 0));
                brightMax = Math.max(brightMax, bright.getSample(x, y, 0));
            }
        }
        assertEquals(255, brightMax);
        assertEquals(Math.round(255 * brightness), darkMax);
    }
}
