package org.rbcgen.entity;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The content of one image: a set of shapes that do not overlap (but may touch each
 * other) and lie completely inside the image.
 * <p>
 * Shapes are placed one after the other at random positions ("random sequential
 * adsorption"): a candidate position is drawn and rejected if the shape could overlap a
 * shape that is already there.
 */
public class Canvas {
    /**
     * Distance in pixels that stays free between the border of the image and the
     * smallest circle enclosing a shape; it leaves room for the line width and for
     * anti-aliasing, so that no outline is cut off.
     */
    public static final double BORDER_MARGIN = 2d;

    /** Number of random positions that are tried before a shape is given up. */
    static final int MAX_TRIES = 100_000;

    private final int width;
    private final int height;
    private final Random random;
    private final List<Shape> shapes;
    private float lineWidth = 1f;
    private double blurSigma = 0d;
    private double brightness = 1d;

    /**
     * Creates an empty canvas.
     *
     * @param width  the width of the image in pixels
     * @param height the height of the image in pixels
     * @param random the source of randomness for sizes, rotations and positions
     */
    public Canvas(int width, int height, Random random) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Image width and height must be positive.");
        }
        this.width = width;
        this.height = height;
        this.random = random;
        this.shapes = new ArrayList<>();
    }

    /**
     * @return the width of the image in pixels
     */
    public int getWidth() {
        return width;
    }

    /**
     * @return the height of the image in pixels
     */
    public int getHeight() {
        return height;
    }

    /**
     * Counts the shapes of one kind.
     *
     * @param type the kind of shape to count
     * @return the number of shapes of that kind on this canvas
     */
    public int countShapes(Shape.ShapeType type) {
        int count = 0;
        for (Shape shape : shapes) {
            if (shape.getType() == type) {
                count++;
            }
        }
        return count;
    }

    /**
     * @return a read-only view of the shapes on this canvas in the order they were added
     */
    public List<Shape> getShapes() {
        return Collections.unmodifiableList(shapes);
    }

    /**
     * @return the line width of the outlines in pixels
     */
    public float getLineWidth() {
        return lineWidth;
    }

    /**
     * @param lineWidth the line width of the outlines in pixels; default is 1
     */
    public void setLineWidth(float lineWidth) {
        if (lineWidth <= 0) {
            throw new IllegalArgumentException("Line width must be positive.");
        }
        this.lineWidth = lineWidth;
    }

    /**
     * @return the standard deviation of the Gaussian blur in pixels; 0 for a sharp image
     */
    public double getBlurSigma() {
        return blurSigma;
    }

    /**
     * @param blurSigma the standard deviation of the Gaussian blur in pixels; default is
     *                  0 for a sharp image
     */
    public void setBlurSigma(double blurSigma) {
        if (blurSigma < 0) {
            throw new IllegalArgumentException("Blur must not be negative.");
        }
        this.blurSigma = blurSigma;
    }

    /**
     * @return the brightness of the image: the factor all pixel values are multiplied with
     */
    public double getBrightness() {
        return brightness;
    }

    /**
     * @param brightness the factor all pixel values are multiplied with, greater than 0
     *                   and at most 1; default is 1 (outlines are white)
     */
    public void setBrightness(double brightness) {
        if (brightness <= 0 || brightness > 1) {
            throw new IllegalArgumentException("Brightness must be greater than 0 and at most 1.");
        }
        this.brightness = brightness;
    }

    /**
     * Renders the canvas: white, anti-aliased outlines on a black background, blurred
     * like an image that is slightly out of focus if a blur is set, and darkened if a
     * brightness below 1 is set.
     *
     * @return a new 8-bit grayscale image
     */
    public BufferedImage generateImage() {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(Color.BLACK);
            graphics.fillRect(0, 0, width, height);
            graphics.setColor(Color.WHITE);
            if (lineWidth != 1f) {
                graphics.setStroke(new BasicStroke(lineWidth));
            }
            for (Shape shape : shapes) {
                shape.draw(graphics);
            }
        } finally {
            graphics.dispose();
        }
        if (blurSigma > 0) {
            blur(image, blurSigma);
        }
        if (brightness < 1) {
            int[] pixels = image.getRaster().getSamples(0, 0, width, height, 0, (int[]) null);
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = (int) Math.round(pixels[i] * brightness);
            }
            image.getRaster().setSamples(0, 0, width, height, 0, pixels);
        }
        return image;
    }

    /**
     * Applies a Gaussian blur in place. Pixels outside the image count as black.
     */
    private static void blur(BufferedImage image, double sigma) {
        int w = image.getWidth();
        int h = image.getHeight();
        int reach = (int) Math.ceil(3 * sigma);
        double[] kernel = new double[2 * reach + 1];
        double sum = 0;
        for (int i = -reach; i <= reach; i++) {
            kernel[i + reach] = Math.exp(-i * i / (2 * sigma * sigma));
            sum += kernel[i + reach];
        }
        for (int i = 0; i < kernel.length; i++) {
            kernel[i] /= sum;
        }
        int[] pixels = image.getRaster().getSamples(0, 0, w, h, 0, (int[]) null);
        double[] horizontal = new double[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double value = 0;
                for (int k = Math.max(-reach, -x); k <= Math.min(reach, w - 1 - x); k++) {
                    value += kernel[k + reach] * pixels[y * w + x + k];
                }
                horizontal[y * w + x] = value;
            }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double value = 0;
                for (int k = Math.max(-reach, -y); k <= Math.min(reach, h - 1 - y); k++) {
                    value += kernel[k + reach] * horizontal[(y + k) * w + x];
                }
                pixels[y * w + x] = (int) Math.min(255, Math.round(value));
            }
        }
        image.getRaster().setSamples(0, 0, w, h, 0, pixels);
    }

    /**
     * Adds an oval or a rectangle with equal probability; see
     * {@link #addRandomShape(int, int, Shape.ShapeType)}.
     *
     * @param radius    half of the minimal width and height of the shape in pixels
     * @param variation the maximal number of pixels by which width and height may exceed
     *                  {@code 2 * radius}
     * @return {@code true} if a free position was found and the shape was added
     */
    public boolean addRandomShape(int radius, int variation) {
        return addRandomShape(radius, variation,
                random.nextBoolean() ? Shape.ShapeType.OVAL : Shape.ShapeType.RECTANGLE);
    }

    /**
     * Adds a shape whose width and height differ by at most {@code variation} pixels from
     * {@code 2 * radius}; see {@link #addRandomShape(int, int, int, Shape.ShapeType)}.
     *
     * @param radius    half of the minimal width and height of the shape in pixels
     * @param variation the maximal number of pixels by which width and height may exceed
     *                  {@code 2 * radius}
     * @param shapeType the kind of shape to add
     * @return {@code true} if a free position was found and the shape was added
     */
    public boolean addRandomShape(int radius, int variation, Shape.ShapeType shapeType) {
        return addRandomShape(radius, 0, variation, shapeType);
    }

    /**
     * Adds a shape with random size, rotation and position. First the size of the shape
     * is drawn uniformly from {@code 2 * radius} to {@code 2 * radius + sizeVariation}
     * (inclusive). Width and height are this size plus, independently, 0 to
     * {@code variation} pixels; so {@code sizeVariation} makes shapes bigger or smaller
     * and {@code variation} makes them less circular. The rotation is drawn uniformly
     * from the full circle. The shape lies completely inside the image and does not
     * overlap any other shape.
     *
     * @param radius        half of the minimal width and height of the shape in pixels
     * @param sizeVariation the maximal number of pixels by which the size of the shape
     *                      may exceed {@code 2 * radius}
     * @param variation     the maximal number of pixels by which width and height may
     *                      exceed the size of the shape
     * @param shapeType     the kind of shape to add
     * @return {@code true} if a free position was found and the shape was added,
     *         {@code false} if the canvas is too crowded (or too small) for another shape
     */
    public boolean addRandomShape(int radius, int sizeVariation, int variation, Shape.ShapeType shapeType) {
        if (radius <= 0 || variation < 0 || sizeVariation < 0) {
            throw new IllegalArgumentException("Radius must be positive and variations must not be negative.");
        }
        for (int tries = 0; tries < MAX_TRIES; tries++) {
            // Without size variation no random number is drawn, so that images generated
            // without it stay the same.
            int size = 2 * radius + (sizeVariation > 0 ? random.nextInt(sizeVariation + 1) : 0);
            int shapeWidth = size + random.nextInt(variation + 1);
            int shapeHeight = size + random.nextInt(variation + 1);
            double angle = random.nextDouble() * 2 * Math.PI;
            Shape candidate = createShape(shapeType, shapeWidth, shapeHeight, angle, random);

            double space = candidate.getMaxRadius() + BORDER_MARGIN;
            int minX = (int) Math.ceil(space - shapeWidth / 2d);
            int maxX = (int) Math.floor(width - space - shapeWidth / 2d);
            int minY = (int) Math.ceil(space - shapeHeight / 2d);
            int maxY = (int) Math.floor(height - space - shapeHeight / 2d);
            if (maxX < minX || maxY < minY) {
                // The shape does not fit into the image at all.
                return false;
            }
            candidate.setX(minX + random.nextInt(maxX - minX + 1));
            candidate.setY(minY + random.nextInt(maxY - minY + 1));

            if (isFree(candidate)) {
                shapes.add(candidate);
                return true;
            }
        }
        return false;
    }

    private boolean isFree(Shape candidate) {
        for (Shape shape : shapes) {
            if (candidate.mayCollideWith(shape)) {
                return false;
            }
        }
        return true;
    }

    private static Shape createShape(Shape.ShapeType shapeType, int width, int height, double angle,
                                     Random random) {
        switch (shapeType) {
            case OVAL:
                return new Oval(width, height, angle);
            case RECTANGLE:
                return new Rectangle(width, height, angle);
            case GRANULOCYTE:
                return new Granulocyte(width, height, angle, random);
            default:
                throw new IllegalArgumentException("Unsupported shape type: " + shapeType);
        }
    }
}
