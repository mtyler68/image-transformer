package com.example.imagetransformer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;
import picocli.CommandLine;
import picocli.CommandLine.ArgGroup;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * Command-line entry point for applying a perspective transformation matrix to an image or MP4 video.
 *
 * <p>Matrix values are a 3×3 homography in row-major order
 * ({@code m00,m01,m02,m10,m11,m12,m20,m21,m22}):
 *
 * <pre>
 *   [ x' ]   [ m00  m01  m02 ] [ x ]
 *   [ y' ] = [ m10  m11  m12 ] [ y ]
 *   [ w' ]   [ m20  m21  m22 ] [ 1 ]
 *
 *   X = x' / w' ,  Y = y' / w'
 * </pre>
 *
 * <p>For convenience, 6 affine values in {@link java.awt.geom.AffineTransform} order
 * ({@code m00,m10,m01,m11,m02,m12}) are also accepted and embedded as a perspective matrix.
 */
@Command(
        name = "image-transformer",
        mixinStandardHelpOptions = true,
        version = "image-transformer 1.0.0",
        description = "Apply a perspective transformation matrix to an image or MP4 video "
                + "and save it with a -transformed suffix."
)
public class ImageTransformerCli implements Callable<Integer> {

    @Spec
    private CommandSpec spec;

    @Parameters(
            index = "0",
            paramLabel = "MEDIA",
            description = "Path to the input image or MP4 video."
    )
    private Path media;

    @ArgGroup(exclusive = true, multiplicity = "1")
    private MatrixInput matrixInput;

    static class MatrixInput {
        @Option(
                names = {"-m", "--matrix"},
                paramLabel = "M00,M01,M02,M10,M11,M12,M20,M21,M22",
                description = "Nine row-major perspective coefficients, or six AffineTransform "
                        + "affine values (m00,m10,m01,m11,m02,m12)."
        )
        private String matrixSpec;

        @Option(
                names = {"-f", "--matrix-file"},
                paramLabel = "FILE",
                description = "Path to a file containing the transformation matrix as "
                        + "comma-separated values (same format as --matrix; whitespace and "
                        + "newlines are ignored)."
        )
        private Path matrixFile;
    }

    @Option(
            names = {"--tile-size"},
            paramLabel = "PIXELS",
            defaultValue = "" + ImageTransformer.DEFAULT_TILE_SIZE,
            description = "Destination tile edge length for parallel processing "
                    + "(default: ${DEFAULT-VALUE})."
    )
    private int tileSize;

    @Option(
            names = {"--max-pixels"},
            paramLabel = "COUNT",
            defaultValue = "" + ImageTransformer.DEFAULT_MAX_OUTPUT_PIXELS,
            description = "Refuse frame/image outputs larger than this many pixels "
                    + "(default: ${DEFAULT-VALUE})."
    )
    private long maxPixels;

    @Option(
            names = {"-q", "--quiet"},
            description = "Suppress progress logging on stderr."
    )
    private boolean quiet;

    @Override
    public Integer call() throws Exception {
        ConsoleLog.setEnabled(!quiet);
        double[] matrix = resolveMatrix();
        Path output = MediaFiles.isVideo(media)
                ? VideoTransformer.transform(media, matrix, tileSize, maxPixels)
                : ImageTransformer.transform(media, matrix, tileSize, maxPixels);
        System.out.println(output);
        return 0;
    }

    private double[] resolveMatrix() {
        if (matrixInput.matrixFile != null) {
            return parseMatrix(readMatrixFile(matrixInput.matrixFile));
        }
        return parseMatrix(matrixInput.matrixSpec);
    }

    private String readMatrixFile(Path path) {
        Path absolute = path.toAbsolutePath().normalize();
        if (!Files.isRegularFile(absolute)) {
            throw new CommandLine.ParameterException(
                    spec.commandLine(),
                    "Matrix file not found: " + absolute);
        }
        try {
            String content = Files.readString(absolute, StandardCharsets.UTF_8);
            // Allow multi-line CSV / whitespace-separated layout by normalizing to commas.
            String normalized = Arrays.stream(content.split("[,\\s]+"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.joining(","));
            if (normalized.isEmpty()) {
                throw new CommandLine.ParameterException(
                        spec.commandLine(),
                        "Matrix file is empty: " + absolute);
            }
            ConsoleLog.info("Loaded matrix from %s", absolute);
            return normalized;
        } catch (IOException e) {
            throw new CommandLine.ParameterException(
                    spec.commandLine(),
                    "Failed to read matrix file " + absolute + ": " + e.getMessage());
        }
    }

    double[] parseMatrix(String value) {
        String[] parts = Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toArray(String[]::new);
        if (parts.length != 9 && parts.length != 6) {
            throw new CommandLine.ParameterException(
                    spec.commandLine(),
                    "Matrix requires 9 perspective values "
                            + "(m00,m01,m02,m10,m11,m12,m20,m21,m22) or 6 affine values, got "
                            + parts.length);
        }
        double[] matrix = new double[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                matrix[i] = Double.parseDouble(parts[i]);
            } catch (NumberFormatException e) {
                throw new CommandLine.ParameterException(
                        spec.commandLine(),
                        "Invalid matrix value at position " + (i + 1) + ": '" + parts[i] + "'");
            }
        }
        return matrix;
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new ImageTransformerCli()).execute(args);
        System.exit(exitCode);
    }
}
