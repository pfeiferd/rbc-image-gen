package org.rbcgen.io;

import org.rbcgen.entity.Canvas;
import org.rbcgen.entity.Shape;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Writes canvases as PNG files into a directory. The file name carries the labels of
 * the image, see {@link #fileName(Canvas, String)}.
 */
public class ImageWriter {
    private final Path outputDirectory;

    /**
     * Creates a writer.
     *
     * @param outputDirectory the directory for the images; it is created when the first
     *                        image is written
     */
    public ImageWriter(Path outputDirectory) {
        this.outputDirectory = outputDirectory;
    }

    /**
     * Renders a canvas and writes it as a PNG file. An existing file with the same name
     * is overwritten.
     *
     * @param canvas the canvas to write
     * @param id     a text that makes the file name unique within the directory
     * @return the path of the written file
     * @throws IOException if the directory cannot be created or the file cannot be written
     */
    public Path write(Canvas canvas, String id) throws IOException {
        Files.createDirectories(outputDirectory);
        Path imageFile = outputDirectory.resolve(fileName(canvas, id));
        if (!ImageIO.write(canvas.generateImage(), "PNG", imageFile.toFile())) {
            throw new IOException("No PNG writer available for " + imageFile);
        }
        return imageFile;
    }

    /**
     * Builds the file name for a canvas. It consists of one part per
     * {@link Shape.ShapeType} (first letter of the type followed by the number of such
     * shapes), the id and the extension, for example {@code O163_R0_G4_s42-00007.png}
     * for an image with 163 ovals, no rectangles and 4 granulocytes.
     *
     * @param canvas the canvas to name
     * @param id     a text that makes the file name unique within the directory
     * @return the file name
     */
    public static String fileName(Canvas canvas, String id) {
        StringBuilder sb = new StringBuilder();
        for (Shape.ShapeType shapeType : Shape.ShapeType.values()) {
            sb.append(shapeType.name().charAt(0));
            sb.append(canvas.countShapes(shapeType));
            sb.append('_');
        }
        return sb.append(id).append(".png").toString();
    }
}
