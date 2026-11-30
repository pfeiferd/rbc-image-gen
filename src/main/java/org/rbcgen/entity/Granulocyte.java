package org.rbcgen.entity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.Random;

/**
 * A cell that imitates a granulocyte (a white blood cell) in dark-field microscopy: an
 * irregular, roundish outline filled with many small grains of different brightness.
 * Granulocytes are visible in the image but must not be counted as ovals.
 * <p>
 * The outline is a circle whose radius is modulated by a few waves around the
 * circumference, so every cell is deformed in its own way – more than the ovals, which
 * are nearly circular.
 */
public class Granulocyte extends BasicShape {
    /** Number of grains per square pixel of the cell. */
    private static final double GRAIN_DENSITY = 0.2;
    /** The outline is modulated by waves with 2 to this many periods around the cell. */
    private static final int MAX_WAVE = 5;
    /** Maximal deformation: the sum of the amplitudes of all waves, relative to the radius. */
    private static final double MAX_DEFORMATION = 0.28;
    /** Number of straight segments the outline is drawn with. */
    private static final int SEGMENTS = 72;

    /** Amplitude (relative to the radius) and phase of each wave of the outline. */
    private final double[][] waves;
    /** Per grain: direction, relative distance from the center, radius in pixels, brightness. */
    private final double[][] grains;

    /**
     * Creates a granulocyte at position (0, 0) with a random outline and random grains.
     *
     * @param width  the mean diameter in horizontal direction (before rotation) in pixels
     * @param height the mean diameter in vertical direction (before rotation) in pixels
     * @param angle  the rotation around the center in radians
     * @param random the source of randomness for outline and grains
     */
    public Granulocyte(int width, int height, double angle, Random random) {
        super(width, height, angle);
        waves = new double[MAX_WAVE - 1][];
        double sum = 0;
        for (int i = 0; i < waves.length; i++) {
            // Long waves are stronger than short ones.
            waves[i] = new double[]{random.nextDouble() / (i + 1), random.nextDouble() * 2 * Math.PI};
            sum += waves[i][0];
        }
        // Between half of and the full maximal deformation.
        double scale = MAX_DEFORMATION * (0.5 + 0.5 * random.nextDouble()) / sum;
        for (double[] wave : waves) {
            wave[0] *= scale;
        }
        int count = (int) Math.round(GRAIN_DENSITY * Math.PI * width * height / 4d);
        grains = new double[count][];
        for (int i = 0; i < count; i++) {
            // Uniformly distributed over the cell, keeping a small distance to the outline.
            grains[i] = new double[]{random.nextDouble() * 2 * Math.PI, 0.9 * Math.sqrt(random.nextDouble()),
                    0.5 + 0.8 * random.nextDouble(), 0.45 + 0.55 * random.nextDouble()};
        }
    }

    /**
     * Returns the deformation of the outline in a direction.
     *
     * @param phi the direction in radians
     * @return the factor the radius of the undeformed cell is multiplied with
     */
    private double deformation(double phi) {
        double factor = 1;
        for (int i = 0; i < waves.length; i++) {
            factor += waves[i][0] * Math.cos((i + 2) * phi + waves[i][1]);
        }
        return factor;
    }

    @Override
    protected void drawShape(Graphics2D graphics) {
        double cx = getCenterX();
        double cy = getCenterY();
        double a = width / 2d;
        double b = height / 2d;
        Path2D.Double outline = new Path2D.Double();
        for (int i = 0; i < SEGMENTS; i++) {
            double phi = 2 * Math.PI * i / SEGMENTS;
            double f = deformation(phi);
            double px = cx + a * f * Math.cos(phi);
            double py = cy + b * f * Math.sin(phi);
            if (i == 0) {
                outline.moveTo(px, py);
            } else {
                outline.lineTo(px, py);
            }
        }
        outline.closePath();
        Color original = graphics.getColor();
        for (double[] grain : grains) {
            double f = deformation(grain[0]) * grain[1];
            double r = grain[2];
            int gray = (int) Math.round(255 * grain[3]);
            graphics.setColor(new Color(gray, gray, gray));
            graphics.fill(new Ellipse2D.Double(cx + a * f * Math.cos(grain[0]) - r,
                    cy + b * f * Math.sin(grain[0]) - r, 2 * r, 2 * r));
        }
        graphics.setColor(original);
        graphics.draw(outline);
    }

    /**
     * @return the number of grains inside the cell
     */
    public int getGrainCount() {
        return grains.length;
    }

    @Override
    public double getMaxRadius() {
        return Math.max(width, height) / 2d * (1 + MAX_DEFORMATION);
    }

    @Override
    public ShapeType getType() {
        return ShapeType.GRANULOCYTE;
    }
}
