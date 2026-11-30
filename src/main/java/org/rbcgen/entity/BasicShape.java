package org.rbcgen.entity;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

/**
 * Common base of all shapes: stores position, size and rotation and takes care of the
 * rotation when drawing.
 */
public abstract class BasicShape implements Shape {
    /** x coordinate of the upper left corner of the unrotated bounding box. */
    protected int x;
    /** y coordinate of the upper left corner of the unrotated bounding box. */
    protected int y;
    /** Width of the unrotated bounding box in pixels. */
    protected final int width;
    /** Height of the unrotated bounding box in pixels. */
    protected final int height;
    /** Rotation around the center in radians. */
    protected final double angle;

    /**
     * Creates a shape at position (0, 0).
     *
     * @param width  the width of the unrotated bounding box in pixels
     * @param height the height of the unrotated bounding box in pixels
     * @param angle  the rotation around the center in radians
     */
    protected BasicShape(int width, int height, double angle) {
        this.width = width;
        this.height = height;
        this.angle = angle;
    }

    @Override
    public void draw(Graphics2D graphics) {
        AffineTransform original = graphics.getTransform();
        graphics.rotate(angle, getCenterX(), getCenterY());
        drawShape(graphics);
        graphics.setTransform(original);
    }

    /**
     * Draws the unrotated outline; the rotation has already been applied to the
     * graphics context.
     *
     * @param graphics the graphics context of the image to draw on
     */
    protected abstract void drawShape(Graphics2D graphics);

    @Override
    public int getX() {
        return x;
    }

    @Override
    public int getY() {
        return y;
    }

    @Override
    public void setX(int x) {
        this.x = x;
    }

    @Override
    public void setY(int y) {
        this.y = y;
    }

    @Override
    public double getCenterX() {
        return x + width / 2d;
    }

    @Override
    public double getCenterY() {
        return y + height / 2d;
    }

    /**
     * @return the width of the unrotated bounding box in pixels
     */
    public int getWidth() {
        return width;
    }

    /**
     * @return the height of the unrotated bounding box in pixels
     */
    public int getHeight() {
        return height;
    }

    /**
     * @return the rotation around the center in radians
     */
    public double getAngle() {
        return angle;
    }
}
