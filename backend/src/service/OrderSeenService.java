package service;

import model.Reservation;
import model.User;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardCopyOption;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Tracks whether cafeteria users have viewed order updates. */
public class OrderSeenService {

    private final Path directory = Path.of("data", "order-seen");

    private final ReservationService reservationService;

    public OrderSeenService(
            ReservationService reservationService)
            throws IOException {

        this.reservationService = reservationService;

        Files.createDirectories(directory);
    }

    private Path getFile(User actor) {

        String userId = actor.getUserId();

        if (!userId.matches("[a-zA-Z0-9-]{1,80}")) {

            throw new IllegalArgumentException(
                    "Invalid user ID.");
        }

        return directory.resolve(userId + ".txt");
    }

    /** Generates a consistent version of current orders. */
    public String getCurrentVersion(User actor)
            throws IOException {

        reservationService.expireDue();

        Reservation[] reservations = reservationService.listFor(actor);

        // Sort by ID to produce a consistent version.
        for (int i = 1; i < reservations.length; i++) {

            Reservation current = reservations[i];

            int j = i - 1;

            while (j >= 0
                    && reservations[j].getReservationId()
                            .compareTo(
                                    current.getReservationId()) > 0) {

                reservations[j + 1] = reservations[j];
                j--;
            }

            reservations[j + 1] = current;
        }

        StringBuilder content = new StringBuilder();

        for (int i = 0; i < reservations.length; i++) {

            Reservation r = reservations[i];

            content.append(r.getReservationId())
                    .append("|")
                    .append(r.getStatus().name())
                    .append("\n");
        }

        try {

            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    content.toString().getBytes(
                            StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException(
                    "Unable to generate order version.", e);
        }
    }

    /** Checks whether order updates remain unseen. */
    public synchronized boolean hasUpdates(User actor)
            throws IOException {

        String currentVersion = getCurrentVersion(actor);

        Path file = getFile(actor);

        if (!Files.exists(file)) {

            return reservationService.listFor(actor).length > 0;
        }

        String seenVersion = Files.readString(
                file,
                StandardCharsets.UTF_8).trim();

        return !currentVersion.equals(seenVersion);
    }

    /** Records that current orders have been viewed. */
    public synchronized void markSeen(
            User actor,
            String version) throws IOException {

        if (version == null
                || !version.matches("[a-f0-9]{64}")) {

            throw new IllegalArgumentException(
                    "Invalid order version.");
        }

        Path target = getFile(actor);

        Path temporary = Files.createTempFile(
                directory,
                "seen-",
                ".tmp");

        try {

            Files.writeString(
                    temporary,
                    version,
                    StandardCharsets.UTF_8);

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
}
