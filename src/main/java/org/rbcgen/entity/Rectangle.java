package org.rbcgen.entity;

import java.awt.Graphics2D;

/**
 * A rectangle, drawn as an outline. Rectangles serve as "noise": figures that are
 * visible in the image but must not be counted.
 */
public class Rectangle extends BasicShape {

    /**
     * Creates a rectangle at position (0, 0).
     *
     * @param width  the width (before rotation) in pixels
     * @param height the height (before rotation) in pixels
     * @param angle  the rotation around the center in radians
     */
    public Rectangle(int width, int height, double angle) {
        super(width, height, angle);
    }

    @Override
    protected void drawShape(Graphics2D graphics) {
        graphics.drawRect(x, y, width, height);
    }

    @Override
    public double getMaxRadius() {
        return Math.sqrt((double) width * width + (double) height * height) / 2d;
    }

    @Override
    public ShapeType getType() {
        return ShapeType.RECTANGLE;
    }
}
