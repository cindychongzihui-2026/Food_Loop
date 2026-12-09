package service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Manages food image validation and storage. */
public class FoodImageService {

    private static final int MAX_IMAGE_SIZE = 5 * 1024 * 1024;

    private final Path imageDirectory = Path.of("data", "food-images");

    public FoodImageService() throws IOException {

        Files.createDirectories(imageDirectory);
    }

    private Path getImagePath(String foodId) {

        if (foodId == null
                || !foodId.matches("[a-zA-Z0-9-]{1,80}")) {

            throw new IllegalArgumentException(
                    "Invalid food ID.");
        }

        return imageDirectory.resolve(foodId + ".image");
    }

    /** Identifies supported image formats. */
    public String detectImageType(byte[] image) {

        if (image == null || image.length < 12) {

            throw new IllegalArgumentException(
                    "Invalid image file.");
        }

        // JPEG signature
        if ((image[0] & 0xFF) == 0xFF
                && (image[1] & 0xFF) == 0xD8
                && (image[2] & 0xFF) == 0xFF) {

            return "image/jpeg";
        }

        // PNG signature
        if ((image[0] & 0xFF) == 0x89
                && image[1] == 0x50
                && image[2] == 0x4E
                && image[3] == 0x47
                && image[4] == 0x0D
                && image[5] == 0x0A
                && image[6] == 0x1A
                && image[7] == 0x0A) {

            return "image/png";
        }

        // WEBP signature
        if (image[0] == 'R'
                && image[1] == 'I'
                && image[2] == 'F'
                && image[3] == 'F'
                && image[8] == 'W'
                && image[9] == 'E'
                && image[10] == 'B'
                && image[11] == 'P') {

            return "image/webp";
        }

        throw new IllegalArgumentException(
                "Only JPG, PNG and WEBP images are supported.");
    }

    /** Validates and stores a food image. */
    public synchronized void saveImage(
            String foodId,
            byte[] image) throws IOException {

        if (image == null || image.length == 0) {

            throw new IllegalArgumentException(
                    "Image cannot be empty.");
        }

        if (image.length > MAX_IMAGE_SIZE) {

            throw new IllegalArgumentException(
                    "Image size cannot exceed 5 MB.");
        }

        detectImageType(image);

        Path target = getImagePath(foodId);

        Path temporary = Files.createTempFile(
                imageDirectory,
                "upload-",
                ".tmp");

        try {

            Files.write(temporary, image);

            try {

                Files.move(
                        temporary,
                        target,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);

            } catch (java.nio.file.AtomicMoveNotSupportedException e) {

                Files.move(
                        temporary,
                        target,
                        StandardCopyOption.REPLACE_EXISTING);
            }

        } finally {

            Files.deleteIfExists(temporary);
        }
    }

    public synchronized boolean hasImage(String foodId) {

        return Files.isRegularFile(
                getImagePath(foodId));
    }

    /** Retrieves a stored food image. */
    public synchronized byte[] readImage(String foodId)
            throws IOException {

        Path path = getImagePath(foodId);

        if (!Files.isRegularFile(path)) {
            return null;
        }

        if (Files.size(path) > MAX_IMAGE_SIZE) {

            throw new IOException(
                    "Stored image exceeds size limit.");
        }

        return Files.readAllBytes(path);
    }
}
