package org.rbcgen.entity;

import java.awt.Graphics2D;

/**
 * An ellipse, drawn as an outline. Ovals are the figures that are to be counted.
 */
public class Oval extends BasicShape {

    /**
     * Creates an oval at position (0, 0).
     *
     * @param width  the length of the horizontal axis (before rotation) in pixels
     * @param height the length of the vertical axis (before rotation) in pixels
     * @param angle  the rotation around the center in radians
     */
    public Oval(int width, int height, double angle) {
        super(width, height, angle);
    }

    @Override
    protected void drawShape(Graphics2D graphics) {
        graphics.drawOval(x, y, width, height);
    }

    @Override
    public double getMaxRadius() {
        return Math.max(width, height) / 2d;
    }

    @Override
    public ShapeType getType() {
        return ShapeType.OVAL;
    }
}
