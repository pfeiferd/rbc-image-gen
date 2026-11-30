package org.rbcgen;

import org.rbcgen.entity.Canvas;
import org.rbcgen.entity.Shape;

import java.util.Random;

/**
 * Generates the contents of synthetic images: black canvases with a random number of
 * white ovals and, optionally, rectangles as noise.
 * <p>
 * All randomness comes from one seeded generator, so the same seed and the same
 * parameters always lead to the same sequence of images.
 */
public class ImageGenerator {
    private final Random random;
    private float lineWidth = 1f;
    private double minBlur = 0d;
    private double maxBlur = 0d;
    private double minBrightness = 1d;
    private double maxBrightness = 1d;
    private int minGranulocytes = 0;
    private int maxGranulocytes = 0;

    /**
     * Creates a generator.
     *
     * @param seed the seed of the random number generator
     */
    public ImageGenerator(long seed) {
        this.random = new Random(seed);
    }

    /**
     * Sets how the outlines are drawn.
     *
     * @param lineWidth the line width in pixels; default is 1
     */
    public void setLineWidth(float lineWidth) {
        if (lineWidth <= 0) {
            throw new IllegalArgumentException("Line width must be positive.");
        }
        this.lineWidth = lineWidth;
    }

    /**
     * Blurs the images like photos that are slightly out of focus. For each image the
     * standard deviation of the Gaussian blur is drawn uniformly from {@code minBlur} to
     * {@code maxBlur}, so the images are not all equally sharp.
     *
     * @param minBlur the smallest standard deviation in pixels; 0 means sharp
     * @param maxBlur the biggest standard deviation in pixels
     */
    public void setBlur(double minBlur, double maxBlur) {
        if (minBlur < 0 || maxBlur < minBlur) {
            throw new IllegalArgumentException("Need 0 <= minBlur <= maxBlur.");
        }
        this.minBlur = minBlur;
        this.maxBlur = maxBlur;
    }

    /**
     * Varies the brightness of the images like photos that are not equally illuminated.
     * For each image a factor is drawn uniformly from {@code minBrightness} to
     * {@code maxBrightness}; all pixel values of the image are multiplied with it.
     *
     * @param minBrightness the smallest factor, greater than 0
     * @param maxBrightness the biggest factor, at most 1; 1 leaves the outlines white
     */
    public void setBrightness(double minBrightness, double maxBrightness) {
        if (minBrightness <= 0 || maxBrightness < minBrightness || maxBrightness > 1) {
            throw new IllegalArgumentException("Need 0 < minBrightness <= maxBrightness <= 1.");
        }
        this.minBrightness = minBrightness;
        this.maxBrightness = maxBrightness;
    }

    /**
     * Adds granulocytes to each image: distracting cells that are roundish like the ovals,
     * but about a third bigger, irregularly deformed and filled with grains. Their number per image
     * is drawn uniformly from {@code min} to {@code max} (inclusive).
     *
     * @param min the minimal number of granulocytes per image
     * @param max the maximal number of granulocytes per image; 0 for none
     */
    public void setGranulocytes(int min, int max) {
        if (min < 0 || max < min) {
            throw new IllegalArgumentException("Need 0 <= min <= max.");
        }
        this.minGranulocytes = min;
        this.maxGranulocytes = max;
    }

    /**
     * Generates the content of the next image with shapes of nearly equal size; see
     * {@link #generate(int, int, int, int, int, int, int, boolean)}.
     *
     * @param width     the width of the image in pixels
     * @param height    the height of the image in pixels
     * @param radius    half of the minimal width and height of a shape in pixels
     * @param variation the maximal number of pixels by which width and height of a shape
     *                  may exceed {@code 2 * radius}
     * @param minShapes the minimal number of shapes
     * @param maxShapes the maximal number of shapes
     * @param noise     if {@code true}, each shape is an oval or a rectangle with equal
     *                  probability; if {@code false}, all shapes are ovals
     * @return the canvas with the placed shapes
     */
    public Canvas generate(int width, int height, int radius, int variation, int minShapes, int maxShapes,
                           boolean noise) {
        return generate(width, height, radius, 0, variation, minShapes, maxShapes, noise);
    }

    /**
     * Generates the content of the next image. The number of shapes is drawn uniformly
     * from {@code minShapes} to {@code maxShapes} (inclusive). If the image gets too
     * crowded to place another shape, it contains fewer shapes; the actual numbers can
     * be read from the returned canvas. Granulocytes, line width, blur and brightness are
     * added as set with {@link #setGranulocytes(int, int)}, {@link #setLineWidth(float)},
     * {@link #setBlur(double, double)} and {@link #setBrightness(double, double)}.
     *
     * @param width         the width of the image in pixels
     * @param height        the height of the image in pixels
     * @param radius        half of the minimal width and height of a shape in pixels
     * @param sizeVariation the maximal number of pixels by which the size of a shape may
     *                      exceed {@code 2 * radius}
     * @param variation     the maximal number of pixels by which width and height of a
     *                      shape may exceed its size
     * @param minShapes     the minimal number of shapes
     * @param maxShapes     the maximal number of shapes
     * @param noise         if {@code true}, each shape is an oval or a rectangle with
     *                      equal probability; if {@code false}, all shapes are ovals
     * @return the canvas with the placed shapes
     */
    public Canvas generate(int width, int height, int radius, int sizeVariation, int variation, int minShapes,
                           int maxShapes, boolean noise) {
        if (minShapes < 0 || maxShapes < minShapes) {
            throw new IllegalArgumentException("Need 0 <= minShapes <= maxShapes.");
        }
        Canvas canvas = new Canvas(width, height, random);
        canvas.setLineWidth(lineWidth);
        int shapes = minShapes + random.nextInt(maxShapes - minShapes + 1);
        // Random numbers for granulocytes, blur and brightness are only drawn if these features are
        // used, so that images generated without them stay the same.
        int granulocytes = maxGranulocytes > 0
                ? minGranulocytes + random.nextInt(maxGranulocytes - minGranulocytes + 1) : 0;
        canvas.setBlurSigma(maxBlur > minBlur ? minBlur + random.nextDouble() * (maxBlur - minBlur) : minBlur);
        canvas.setBrightness(maxBrightness > minBrightness
                ? minBrightness + random.nextDouble() * (maxBrightness - minBrightness) : minBrightness);
        boolean success = true;
        // Granulocytes first: they are bigger and would not find room in a crowded image.
        for (int i = 0; i < granulocytes && success; i++) {
            success = canvas.addRandomShape(radius + Math.max(2, radius * 3 / 10), sizeVariation, variation + 2,
                    Shape.ShapeType.GRANULOCYTE);
        }
        for (int i = 0; i < shapes && success; i++) {
            Shape.ShapeType type = noise && random.nextBoolean() ? Shape.ShapeType.RECTANGLE : Shape.ShapeType.OVAL;
            success = canvas.addRandomShape(radius, sizeVariation, variation, type);
        }
        return canvas;
    }

    /**
     * Exposes the random number generator for subclasses.
     *
     * @return the random number generator
     */
    protected Random getRandom() {
        return random;
    }
}
