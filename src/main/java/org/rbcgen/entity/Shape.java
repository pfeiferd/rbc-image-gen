package org.rbcgen.entity;

import java.awt.Graphics2D;

/**
 * A geometric figure that can be placed on a {@link Canvas} and drawn as a white outline.
 * <p>
 * A shape is described by the upper left corner of its (unrotated) bounding box, by the
 * width and height of that box and by a rotation around the center of the box.
 */
public interface Shape {

    /** The kinds of shapes the generator knows. */
    enum ShapeType {
        /** An ellipse; the figure that is to be counted. */
        OVAL,
        /** A rectangle; used as distracting "noise". */
        RECTANGLE,
        /** A granulated cell; a distracting figure that looks like a white blood cell. */
        GRANULOCYTE
    }

    /**
     * Draws the outline of the shape in the current color of the graphics context.
     *
     * @param graphics the graphics context of the image to draw on
     */
    void draw(Graphics2D graphics);

    /**
     * Returns the radius of the smallest circle around the center of the shape that
     * contains the whole shape, whatever its rotation is.
     *
     * @return the radius in pixels
     */
    double getMaxRadius();

    /**
     * @return the x coordinate of the upper left corner of the unrotated bounding box
     */
    int getX();

    /**
     * @return the y coordinate of the upper left corner of the unrotated bounding box
     */
    int getY();

    /**
     * @param x the x coordinate of the upper left corner of the unrotated bounding box
     */
    void setX(int x);

    /**
     * @param y the y coordinate of the upper left corner of the unrotated bounding box
     */
    void setY(int y);

    /**
     * @return the x coordinate of the center of the shape
     */
    double getCenterX();

    /**
     * @return the y coordinate of the center of the shape
     */
    double getCenterY();

    /**
     * @return the kind of this shape
     */
    ShapeType getType();

    /**
     * Checks conservatively whether this shape and another one could overlap. The check
     * compares the distance of the two centers with the sum of the two maximal radii, so
     * it never misses an overlap but may report one where the rotated shapes just miss
     * each other. Shapes that pass the check may still touch each other.
     *
     * @param other the other shape
     * @return {@code true} if the shapes may overlap
     */
    default boolean mayCollideWith(Shape other) {
        double xDiff = getCenterX() - other.getCenterX();
        double yDiff = getCenterY() - other.getCenterY();
        double distance = Math.sqrt(xDiff * xDiff + yDiff * yDiff);
        return distance < getMaxRadius() + other.getMaxRadius();
    }
}
