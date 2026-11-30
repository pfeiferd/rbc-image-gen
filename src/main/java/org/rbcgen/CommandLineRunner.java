package org.rbcgen;

import org.rbcgen.io.ImageWriter;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.Callable;

/**
 * Command line interface of the generator: reads the options, generates the requested
 * number of images and writes them as PNG files.
 */
@Command(name = "rbc-image-gen", mixinStandardHelpOptions = true,
        version = "rbc-image-gen 1.0.0",
        description = "Generates synthetic grayscale images with white ovals on a black background. "
                + "The number of ovals is part of each file name (O<ovals>_R<rectangles>_G<granulocytes>_s<seed>-<index>.png).")
public class CommandLineRunner implements Callable<Integer> {

    @Option(names = {"-o", "--output"},
            description = "The directory for the generated images; it is created if necessary. Default: ${DEFAULT-VALUE}")
    private Path outputPath = Paths.get("data");

    @Option(names = {"-n", "--number"},
            description = "The number of images to generate. Default: ${DEFAULT-VALUE}")
    private int amount = 50;

    @Option(names = {"-iw", "--imageWidth"},
            description = "The width of the images in pixels. Default: ${DEFAULT-VALUE}")
    private int imageWidth = 800;

    @Option(names = {"-ih", "--imageHeight"},
            description = "The height of the images in pixels. Default: ${DEFAULT-VALUE}")
    private int imageHeight = 600;

    @Option(names = {"-r", "--radius"},
            description = "Half of the minimal width and height of a shape in pixels. Default: ${DEFAULT-VALUE}")
    private int shapeRadius = 10;

    @Option(names = {"-v", "--variation"},
            description = "Width and height of each shape are drawn independently and uniformly from "
                    + "2 * radius to 2 * radius + variation (inclusive). Default: ${DEFAULT-VALUE}")
    private int variation = 1;

    @Option(names = {"-sv", "--sizeVariation"},
            description = "Makes shapes differ in size: the size of each shape is drawn uniformly from "
                    + "2 * radius to 2 * radius + sizeVariation (inclusive); --variation is added to that. "
                    + "Default: ${DEFAULT-VALUE}")
    private int sizeVariation = 0;

    @Option(names = {"-lw", "--lineWidth"},
            description = "The line width of the outlines in pixels. Default: ${DEFAULT-VALUE}")
    private float lineWidth = 1f;

    @Option(names = {"-b", "--blur"},
            description = "Blurs the images: the standard deviation of a Gaussian blur in pixels. "
                    + "Default: ${DEFAULT-VALUE} (sharp)")
    private double blur = 0d;

    @Option(names = {"-bm", "--maxBlur"},
            description = "Varies the blur: for each image it is drawn uniformly from --blur to this value. "
                    + "Default (0): the same blur for all images.")
    private double maxBlur = 0d;

    @Option(names = {"-br", "--minBrightness"},
            description = "Varies the brightness: for each image a factor is drawn uniformly from this value "
                    + "to 1 and all pixel values are multiplied with it. Default: ${DEFAULT-VALUE} (no variation)")
    private double minBrightness = 1d;

    @Option(names = {"-g", "--maxGranulocytes"},
            description = "Adds distracting cells that look like granulocytes (bigger than the ovals, "
                    + "irregularly deformed, filled with grains): their number per image is drawn uniformly from "
                    + "minGranulocytes to this maximum. Default: ${DEFAULT-VALUE}")
    private int maxGranulocytes = 0;

    @Option(names = {"-gi", "--minGranulocytes"},
            description = "The minimal number of granulocytes per image. Default: ${DEFAULT-VALUE}")
    private int minGranulocytes = 0;

    @Option(names = {"-m", "--maxShapesPerImage"},
            description = "The maximal number of shapes per image. The number of shapes is drawn uniformly "
                    + "between minimum and maximum. If an image gets too crowded, it contains fewer shapes. "
                    + "Default (0): a number that fits well into the image.")
    private int maxShapesPerImage = 0;

    @Option(names = {"-mi", "--minShapesPerImage"},
            description = "The minimal number of shapes per image. Default (-1): a quarter of the maximum.")
    private int minShapesPerImage = -1;

    @Option(names = {"-no", "--noise"},
            description = "Adds noise: each shape is an oval or a rectangle with equal probability.")
    private boolean noise = false;

    @Option(names = {"-s", "--seed"},
            description = "The seed of the random number generator. The same seed and the same options "
                    + "lead to the same images. Default: ${DEFAULT-VALUE}")
    private long seed = 42;

    /**
     * Creates a runner with default option values; picocli fills in the options.
     */
    public CommandLineRunner() {
    }

    /**
     * Generates and writes the images.
     *
     * @return the exit code: 0 on success, 1 if an image could not be written, 2 for
     *         invalid option values
     */
    @Override
    public Integer call() {
        if (amount < 0 || imageWidth <= 0 || imageHeight <= 0 || shapeRadius <= 0 || variation < 0
                || maxShapesPerImage < 0 || sizeVariation < 0 || blur < 0 || lineWidth <= 0
                || minBrightness <= 0 || minBrightness > 1 || (maxBlur != 0 && maxBlur < blur) || minGranulocytes < 0 || maxGranulocytes < minGranulocytes) {
            System.err.println("Invalid option value: minBrightness must be greater than 0 and at most 1, "
                    + "maxBlur must not be less than blur, maxGranulocytes not "
                    + "less than minGranulocytes; number, variation, sizeVariation, blur, granulocytes and "
                    + "maxShapesPerImage must not be negative; imageWidth, imageHeight, radius and lineWidth "
                    + "must be positive.");
            return 2;
        }
        int max = maxShapesPerImage > 0 ? maxShapesPerImage
                : defaultMaxShapes(imageWidth, imageHeight, shapeRadius + (sizeVariation + 1) / 2, noise);
        int min = minShapesPerImage >= 0 ? minShapesPerImage : max / 4;
        if (min > max) {
            System.err.println("Invalid option value: minShapesPerImage (" + min
                    + ") is greater than maxShapesPerImage (" + max + ").");
            return 2;
        }

        long start = System.currentTimeMillis();
        System.out.printf("Generating %d images of %dx%d pixels with %d to %d shapes into %s (seed %d)%n",
                amount, imageWidth, imageHeight, min, max, outputPath.toAbsolutePath().normalize(), seed);

        ImageGenerator generator = new ImageGenerator(seed);
        generator.setLineWidth(lineWidth);
        generator.setBlur(blur, Math.max(blur, maxBlur));
        generator.setBrightness(minBrightness, 1d);
        generator.setGranulocytes(minGranulocytes, maxGranulocytes);
        ImageWriter writer = new ImageWriter(outputPath);
        try {
            for (int i = 0; i < amount; i++) {
                writer.write(generator.generate(imageWidth, imageHeight, shapeRadius, sizeVariation, variation, min,
                        max, noise),
                        String.format("s%d-%05d", seed, i));
                if ((i + 1) % 50 == 0 && i + 1 < amount) {
                    System.out.printf("  %d of %d%n", i + 1, amount);
                }
            }
        } catch (IOException e) {
            System.err.println("Could not write image: " + e.getMessage());
            return 1;
        }
        System.out.printf("Done after %d ms.%n", System.currentTimeMillis() - start);
        return 0;
    }

    /**
     * Heuristic for the number of shapes that fit well into an image: about half of the
     * squares with an edge length of {@code 2 * radius} that tile the image (a third
     * with noise, as rectangles need more room).
     *
     * @param width  the width of the image in pixels
     * @param height the height of the image in pixels
     * @param radius half of the minimal width and height of a shape in pixels
     * @param noise  whether rectangles are added as noise
     * @return the suggested maximal number of shapes, at least 1
     */
    static int defaultMaxShapes(int width, int height, int radius, boolean noise) {
        long cells = (long) width * height / (4L * radius * radius);
        return (int) Math.max(1, Math.min(Integer.MAX_VALUE, cells / (noise ? 3 : 2)));
    }

    /**
     * Starts the generator.
     *
     * @param args the command line arguments; {@code --help} lists the options
     */
    public static void main(String... args) {
        System.exit(new CommandLine(new CommandLineRunner()).execute(args));
    }
}
