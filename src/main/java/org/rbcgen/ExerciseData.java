package org.rbcgen;

import org.rbcgen.io.ImageWriter;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Generates exactly the data set of the lab exercise "Einfache Bilderkennung mit
 * neuronalen Netzen": 300 images for training and validation in the directory
 * {@code data} and 100 different images for the final test in the directory
 * {@code test}. Each directory is also packed into a zip file next to it
 * ({@code data.zip} and {@code test.zip}).
 * <p>
 * All parameters including the seeds are fixed, so every run on every machine produces
 * the same images. The Maven build runs this class in the phase {@code package} and
 * writes everything to the directory {@code target}.
 */
public final class ExerciseData {
    /** Width of the images in pixels. */
    public static final int IMAGE_WIDTH = 800;
    /** Height of the images in pixels. */
    public static final int IMAGE_HEIGHT = 600;
    /** Half of the minimal width and height of an oval in pixels. */
    public static final int RADIUS = 10;
    /** Width and height of an oval are {@code 2 * RADIUS} plus 0 to {@code VARIATION} pixels. */
    public static final int VARIATION = 1;
    /** Minimal number of ovals per image. */
    public static final int MIN_OVALS = 150;
    /** Maximal number of ovals per image. */
    public static final int MAX_OVALS = 600;
    /** Line width of the outlines in pixels. */
    public static final float LINE_WIDTH = 2f;
    /** Smallest blur of an image: standard deviation of the Gaussian blur in pixels. */
    public static final double MIN_BLUR = 1.0;
    /** Biggest blur of an image: standard deviation of the Gaussian blur in pixels. */
    public static final double MAX_BLUR = 1.5;

    /** Number of images for training and validation. */
    public static final int DATA_IMAGES = 300;
    /** Seed for the images for training and validation. */
    public static final long DATA_SEED = 2026;
    /** Number of images for the final test. */
    public static final int TEST_IMAGES = 100;
    /** Seed for the images for the final test. */
    public static final long TEST_SEED = 1932;

    /** Time stamp of all zip entries, fixed to keep the zip files reproducible in every time zone. */
    private static final LocalDateTime ZIP_ENTRY_TIME = LocalDateTime.of(2026, 1, 1, 0, 0);

    private ExerciseData() {
    }

    /**
     * Generates one part of the data set. PNG files that are already in the directory are deleted
     * first, so images of an earlier run with other parameters cannot get mixed in.
     *
     * @param directory the directory for the images
     * @param images    the number of images
     * @param seed      the seed of the random number generator
     * @throws IOException if an old image cannot be deleted or an image cannot be written
     */
    static void generate(Path directory, int images, long seed) throws IOException {
        if (Files.isDirectory(directory)) {
            List<Path> old;
            try (Stream<Path> stream = Files.list(directory)) {
                old = stream.filter(file -> file.getFileName().toString().endsWith(".png"))
                        .collect(Collectors.toList());
            }
            for (Path file : old) {
                Files.delete(file);
            }
        }
        ImageGenerator generator = new ImageGenerator(seed);
        generator.setLineWidth(LINE_WIDTH);
        generator.setBlur(MIN_BLUR, MAX_BLUR);
        ImageWriter writer = new ImageWriter(directory);
        for (int i = 0; i < images; i++) {
            writer.write(generator.generate(IMAGE_WIDTH, IMAGE_HEIGHT, RADIUS, VARIATION, MIN_OVALS, MAX_OVALS,
                    false), String.format("s%d-%05d", seed, i));
        }
        System.out.printf("%d images written to %s%n", images, directory.toAbsolutePath().normalize());
    }

    /**
     * Packs all files of a directory into a zip file next to it, for example
     * {@code data} into {@code data.zip}. The entries are named
     * {@code <directory>/<file>}, sorted by name and carry a fixed time stamp, so the
     * same files always give the same zip file.
     *
     * @param directory the directory to pack
     * @return the path of the zip file
     * @throws IOException if a file cannot be read or the zip file cannot be written
     */
    static Path zip(Path directory) throws IOException {
        String name = directory.getFileName().toString();
        Path zipFile = directory.resolveSibling(name + ".zip");
        List<Path> files;
        try (Stream<Path> stream = Files.list(directory)) {
            files = stream.filter(Files::isRegularFile).sorted().collect(Collectors.toList());
        }
        try (OutputStream out = Files.newOutputStream(zipFile); ZipOutputStream zip = new ZipOutputStream(out)) {
            for (Path file : files) {
                ZipEntry entry = new ZipEntry(name + "/" + file.getFileName());
                entry.setTimeLocal(ZIP_ENTRY_TIME);
                zip.putNextEntry(entry);
                Files.copy(file, zip);
                zip.closeEntry();
            }
        }
        System.out.printf("%d files packed into %s%n", files.size(), zipFile.toAbsolutePath().normalize());
        return zipFile;
    }

    /**
     * Generates the data set.
     *
     * @param args optionally the base directory in which {@code data}, {@code test} and
     *             the two zip files are created; default is the current directory
     */
    public static void main(String[] args) {
        Path base = Paths.get(args.length > 0 ? args[0] : ".");
        try {
            generate(base.resolve("data"), DATA_IMAGES, DATA_SEED);
            generate(base.resolve("test"), TEST_IMAGES, TEST_SEED);
            zip(base.resolve("data"));
            zip(base.resolve("test"));
        } catch (IOException e) {
            System.err.println("Could not write data set: " + e.getMessage());
            System.exit(1);
        }
    }
}
