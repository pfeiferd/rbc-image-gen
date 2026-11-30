# Data generator for the neural network exercise

This project generates synthetic grayscale images that imitate blood cells in dark-field
microscopy: white ovals for the red blood cells. The images are the data set of the exercise
"Einfache Bilderkennung mit neuronalen Netzen" of a machine learning lab course. The task
there is to count the ovals with a neural network.

| Image of the exercise | Sharp, with rectangles as noise (`--noise`) |
|---|---|
| ![800x600 image with 332 ovals](img/example-exercise.png) | ![400x300 image with ovals and rectangles](img/example-noise.png) |

## Requirements

- Java 17 or newer
- Maven 3.6.3 or newer

## Generating the data set of the exercise

```
git clone https://github.com/pfeiferd/rbc-image-gen.git
cd rbc-image-gen
mvn package
```

Besides building the project, this writes

- 300 images for training and validation to `target/data/` and
- 100 different images for the final test to `target/test/`.

Both directories are also packed as `target/data.zip` and `target/test.zip`.

All parameters including the seeds of the random number generator are fixed in the class
`ExerciseData`, so everybody gets the same images. `mvn clean` removes them again.

Properties of these images:

- 800x600 pixels, 8-bit grayscale, PNG.
- Each image shows between 150 and 600 ovals (inclusive, uniformly distributed).
- Width and height of an oval are 20 or 21 pixels each, chosen independently. Every oval is
  rotated by a random angle. The ovals are drawn as outlines with a line width of two pixels.
- The ovals do not overlap, but they may touch each other. No oval is cut off by the border.
- Every image is blurred (Gaussian blur with a standard deviation between 1.0 and 1.5 pixels,
  drawn per image), like photos that are not equally sharp.

## File names

The file name carries the labels of an image:

```
O<ovals>_R<rectangles>_G<granulocytes>_s<seed>-<index>.png
```

For example, `O332_R0_G0_s2026-00073.png` shows 332 ovals, no rectangles and no granulocytes;
it is image number 73 of the run with seed 2026. The images of the exercise contain neither
rectangles nor granulocytes (distracting cells that look like white blood cells); both can be
added with options, see below.

## Generating other images

`mvn package` also runs the tests and builds a runnable jar with all dependencies:

```
java -jar target/rbc-image-gen.jar --help
```

```
Usage: rbc-image-gen [-hV] [-no] [-b=<blur>] [-bm=<maxBlur>]
                     [-br=<minBrightness>] [-g=<maxGranulocytes>]
                     [-gi=<minGranulocytes>] [-ih=<imageHeight>]
                     [-iw=<imageWidth>] [-lw=<lineWidth>]
                     [-m=<maxShapesPerImage>] [-mi=<minShapesPerImage>]
                     [-n=<amount>] [-o=<outputPath>] [-r=<shapeRadius>]
                     [-s=<seed>] [-sv=<sizeVariation>] [-v=<variation>]
Generates synthetic grayscale images with white ovals on a black background.
The number of ovals is part of each file name
(O<ovals>_R<rectangles>_G<granulocytes>_s<seed>-<index>.png).
  -b, --blur=<blur>       Blurs the images: the standard deviation of a
                            Gaussian blur in pixels. Default: 0.0 (sharp)
      -bm, --maxBlur=<maxBlur>
                          Varies the blur: for each image it is drawn uniformly
                            from --blur to this value. Default (0): the same
                            blur for all images.
      -br, --minBrightness=<minBrightness>
                          Varies the brightness: for each image a factor is
                            drawn uniformly from this value to 1 and all pixel
                            values are multiplied with it. Default: 1.0 (no
                            variation)
  -g, --maxGranulocytes=<maxGranulocytes>
                          Adds distracting cells that look like granulocytes
                            (bigger than the ovals, irregularly deformed,
                            filled with grains): their number per image is
                            drawn uniformly from minGranulocytes to this
                            maximum. Default: 0
      -gi, --minGranulocytes=<minGranulocytes>
                          The minimal number of granulocytes per image.
                            Default: 0
  -h, --help              Show this help message and exit.
      -ih, --imageHeight=<imageHeight>
                          The height of the images in pixels. Default: 600
      -iw, --imageWidth=<imageWidth>
                          The width of the images in pixels. Default: 800
      -lw, --lineWidth=<lineWidth>
                          The line width of the outlines in pixels. Default: 1.0
  -m, --maxShapesPerImage=<maxShapesPerImage>
                          The maximal number of shapes per image. The number of
                            shapes is drawn uniformly between minimum and
                            maximum. If an image gets too crowded, it contains
                            fewer shapes. Default (0): a number that fits well
                            into the image.
      -mi, --minShapesPerImage=<minShapesPerImage>
                          The minimal number of shapes per image. Default (-1):
                            a quarter of the maximum.
  -n, --number=<amount>   The number of images to generate. Default: 50
      -no, --noise        Adds noise: each shape is an oval or a rectangle with
                            equal probability.
  -o, --output=<outputPath>
                          The directory for the generated images; it is created
                            if necessary. Default: data
  -r, --radius=<shapeRadius>
                          Half of the minimal width and height of a shape in
                            pixels. Default: 10
  -s, --seed=<seed>       The seed of the random number generator. The same
                            seed and the same options lead to the same images.
                            Default: 42
      -sv, --sizeVariation=<sizeVariation>
                          Makes shapes differ in size: the size of each shape
                            is drawn uniformly from 2 * radius to 2 * radius +
                            sizeVariation (inclusive); --variation is added to
                            that. Default: 0
  -v, --variation=<variation>
                          Width and height of each shape are drawn
                            independently and uniformly from 2 * radius to 2 *
                            radius + variation (inclusive). Default: 1
  -V, --version           Print version information and exit.
```

Example: 1000 additional images like those of the exercise, with another seed:

```
java -jar target/rbc-image-gen.jar -o more -n 1000 -mi 150 -m 600 -lw 2 -b 1 -bm 1.5 -s 7
```

Notes:

- The file name always states the number of shapes that are really in the image. If an image is
  too crowded for the requested number, it gets fewer shapes.
- Images are reproducible: the same seed and the same options give the same images.

## API documentation

`mvn javadoc:javadoc` writes the Javadoc to `target/reports/apidocs`.

## How it works

`ImageGenerator` draws the number of shapes for an image and lets `Canvas` place them one after
the other: a random size, rotation and position is drawn and rejected if the shape could overlap
one that is already there. `Canvas` renders the image with Java 2D, blurs and darkens it;
`ImageWriter` writes the PNG file.
`CommandLineRunner` is the command line interface, `ExerciseData` generates the fixed data set
of the exercise.

## License

Apache License, Version 2.0, see [LICENSE](LICENSE).
