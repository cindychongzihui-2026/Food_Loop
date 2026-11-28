package util;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;

import java.nio.file.StandardOpenOption;

public class FileManager {

    // Ensure that the file exists.
    public static void ensureFileExists(String filePath)
            throws IOException {

        Path path = Path.of(filePath);

        Path parent = path.getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        if (!Files.exists(path)) {
            Files.createFile(path);
        }
    }

    // Read all lines from a text file.
    public static String[] readLines(
            String filePath, int capacity)
            throws IOException {

        if (capacity < 0) {
            throw new IllegalArgumentException(
                    "Capacity cannot be negative.");
        }

        ensureFileExists(filePath);

        String[] lines = new String[capacity];
        int count = 0;

        try (BufferedReader reader =
                Files.newBufferedReader(
                        Path.of(filePath),
                        StandardCharsets.UTF_8)) {

            String line;

            while ((line = reader.readLine()) != null) {

                if (count >= capacity) {
                    throw new IOException(
                            "File exceeds array capacity.");
                }

                lines[count] = line;
                count++;
            }
        }

        // Return a compact array.
        String[] result = new String[count];

        for (int i = 0; i < count; i++) {
            result[i] = lines[i];
        }

        return result;
    }

    // Write all lines using temporary file replacement.
    public static void writeLines(
            String filePath,
            String[] lines,
            int count) throws IOException {

        writeAtomically(filePath, lines, count);
    }

    // Write data to a temporary file first.
    public static void writeAtomically(
            String filePath,
            String[] lines,
            int count) throws IOException {

        if (lines == null || count < 0
                || count > lines.length) {

            throw new IllegalArgumentException(
                    "Invalid array or count.");
        }

        Path target = Path.of(filePath);
        Path parent = target.toAbsolutePath().getParent();

        Files.createDirectories(parent);

        Path tempFile = Files.createTempFile(
                parent, "foodloop-", ".tmp");

        try {

            // Write to temporary file.
            try (BufferedWriter writer =
                    Files.newBufferedWriter(
                            tempFile,
                            StandardCharsets.UTF_8)) {

                for (int i = 0; i < count; i++) {

                    if (lines[i] == null
                            || lines[i].contains("\n")
                            || lines[i].contains("\r")) {

                        throw new IOException(
                                "Invalid record at index " + i);
                    }

                    writer.write(lines[i]);
                    writer.newLine();
                }
            }

            // Replace original file.
            try {

                Files.move(
                        tempFile,
                        target,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);

            } catch (AtomicMoveNotSupportedException e) {

                // Fallback if atomic move is unsupported.
                Files.move(
                        tempFile,
                        target,
                        StandardCopyOption.REPLACE_EXISTING);
            }

        } finally {

            Files.deleteIfExists(tempFile);
        }
    }

    // Append one record to the file.
    public static void appendLine(
            String filePath, String line)
            throws IOException {

        if (line == null
                || line.contains("\n")
                || line.contains("\r")) {

            throw new IllegalArgumentException(
                    "Invalid line.");
        }

        ensureFileExists(filePath);

        try (BufferedWriter writer =
                Files.newBufferedWriter(
                        Path.of(filePath),
                        StandardCharsets.UTF_8,
                        StandardOpenOption.APPEND)) {

            writer.write(line);
            writer.newLine();
        }
    }
}
