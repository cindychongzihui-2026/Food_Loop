package service;

import exception.InvalidWasteRecordException;
import model.WasteRecord;
import model.Reservation;
import model.ReservationStatus;
import model.User;
import model.ImpactSummary;
import java.time.LocalDate;

/** Manages waste records and calculates sustainability impact. */
public class ImpactService {
        private final ReservationService reservationService;

    public ImpactService(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /** Calculates sustainability impact statistics. */
    public ImpactSummary calculateImpact(User actor) {
        return calculateImpact(actor, reservationService.listCollected());
    }
        private final WasteRecord[] wasteRecords = new WasteRecord[2000];
    private int wasteCount = 0;
    private void validateWasteRecord(WasteRecord record)
            throws InvalidWasteRecordException {
                if (record.getLeftoverQuantity() < 0) {
            throw new InvalidWasteRecordException(
                    "Leftover quantity cannot be negative.");
        }
                if (record.getDate() == null || record.getDate().isAfter(LocalDate.now())) {
            throw new InvalidWasteRecordException(
                    "Waste record date is missing or in the future.");
        }
                if (record.getFoodCategory() == null || record.getFoodCategory().isBlank()) {
            throw new InvalidWasteRecordException("Food category cannot be empty.");
        }
                if (record.getReason() == null || record.getReason().isBlank()) {
            throw new InvalidWasteRecordException("Waste reason cannot be empty.");
        }
                String category = record.getFoodCategory();
        String reason = record.getReason();

        if (category.contains("|") || category.contains("\n") || category.contains("\r")
                || reason.contains("|") || reason.contains("\n") || reason.contains("\r")) {
            throw new InvalidWasteRecordException(
                    "Food category and reason cannot contain | or line breaks.");
        }
        double weight = record.getWasteKg();

        if (!Double.isFinite(weight) || weight < 0) {
            throw new InvalidWasteRecordException(
                    "Waste weight must be a finite number of 0 kg or more.");
        }
            }
            private WasteRecord[] wasteRecordsFor(User actor) {
        String role = actor.getRole();
        WasteRecord[] matches = new WasteRecord[wasteCount];
        int matchCount = 0;

        for (int i = 0; i < wasteCount; i++) {
            WasteRecord record = wasteRecords[i];

            if ("ADMIN".equals(role)
                    || ("CAFETERIA".equals(role)
                    && actor.getUserId().equals(record.getCafeteriaId()))) {
                matches[matchCount] = record;
                matchCount++;
            }
        }

        WasteRecord[] result = new WasteRecord[matchCount];
        System.arraycopy(matches, 0, result, 0, matchCount);
        return result;
    }
    private double totalWasteKg(WasteRecord[] records) {
        double total = 0;

        for (WasteRecord record : records) {
            total += record.getWasteKg();
        }

        return total;
    }
                    synchronized ImpactSummary calculateImpact(User actor, Reservation[] reservations) {
        if (actor == null || !actor.isActive()) {
            throw new SecurityException("An active account is required.");
        }
        double recordedWasteKg = totalWasteKg(wasteRecordsFor(actor));
        long mealsRescued = 0;
        long moneySavedCents = 0;

        for (Reservation reservation : reservations) {
            boolean canSeeReservation = switch (actor.getRole()) {
                case "STUDENT" -> actor.getUserId().equals(reservation.getStudentId());
                case "CAFETERIA" -> actor.getUserId().equals(reservation.getCafeteriaId());
                case "ADMIN" -> true;
                default -> false;
            };

            if (canSeeReservation && reservation.getStatus() == ReservationStatus.COLLECTED) {
                mealsRescued += reservation.getQuantity();
                moneySavedCents += reservation.calculateMoneySavedCents();
            }
        }

        return new ImpactSummary(mealsRescued, moneySavedCents, recordedWasteKg);
    }
        /** Retrieves accessible waste records. */
        public synchronized WasteRecord[] listWaste(User actor) {
        if (actor == null || !actor.isActive()) {
            throw new SecurityException("An active account is required.");
        }

        String role = actor.getRole();
        if (!"CAFETERIA".equals(role) && !"ADMIN".equals(role)) {
            throw new SecurityException("Only cafeterias and admins can view waste records.");
        }

        return wasteRecordsFor(actor);
    }
    private String toWasteLine(WasteRecord record) {
        return String.join("|",
                record.getRecordId(),
                record.getCafeteriaId(),
                record.getDate().toString(),
                record.getFoodCategory(),
                Integer.toString(record.getLeftoverQuantity()),
                Double.toString(record.getWasteKg()),
                record.getReason());
    }
        private WasteRecord fromWasteLine(String line) throws InvalidWasteRecordException {
        String[] fields = line.split("\\|", -1);

        if (fields.length != 7 || fields[0].isBlank() || fields[1].isBlank()) {
            throw new InvalidWasteRecordException("Invalid saved waste record.");
        }

        try {
            WasteRecord record = new WasteRecord(
                    fields[0], fields[1], LocalDate.parse(fields[2]), fields[3],
                    Integer.parseInt(fields[4]), Double.parseDouble(fields[5]), fields[6]);
            validateWasteRecord(record);
            return record;
        } catch (NumberFormatException | java.time.format.DateTimeParseException e) {
            throw new InvalidWasteRecordException("Invalid date or number in saved waste record.");
        }
    }
        private String[] wasteLines() {
        String[] lines = new String[wasteCount];

        for (int i = 0; i < wasteCount; i++) {
            lines[i] = toWasteLine(wasteRecords[i]);
        }

        return lines;
    }
        /** Saves waste records to persistent storage. */
        public synchronized void save() throws java.io.IOException {
        String[] lines = wasteLines();
        util.FileManager.writeLines("data/waste_records.txt", lines, lines.length);
    }
        /** Loads waste records from persistent storage. */
        public synchronized void load() throws java.io.IOException, InvalidWasteRecordException {
        String[] lines = util.FileManager.readLines(
                "data/waste_records.txt", wasteRecords.length);
        WasteRecord[] loaded = new WasteRecord[lines.length];

        for (int i = 0; i < lines.length; i++) {
            loaded[i] = fromWasteLine(lines[i]);

            for (int j = 0; j < i; j++) {
                if (loaded[j].getRecordId().equals(loaded[i].getRecordId())) {
                    throw new InvalidWasteRecordException(
                            "Duplicate waste record ID: " + loaded[i].getRecordId());
                }
            }
        }

        System.arraycopy(loaded, 0, wasteRecords, 0, loaded.length);
        wasteCount = loaded.length;
    }
        private void validateWasteSubmission(User actor, WasteRecord record)
            throws InvalidWasteRecordException {
        if (actor == null || !actor.isActive() || !"CAFETERIA".equals(actor.getRole())) {
            throw new SecurityException("Only active cafeteria accounts can record waste.");
        }

        if (record == null) {
            throw new InvalidWasteRecordException("A waste record is required.");
        }

        validateWasteRecord(record);
    }
        private WasteRecord storeWasteRecord(WasteRecord record) throws java.io.IOException {
        wasteRecords[wasteCount] = record;
        wasteCount++;

        try {
            save();
            return record;
        } catch (java.io.IOException error) {
            wasteCount--;
            wasteRecords[wasteCount] = null;
            throw error;
        }
    }
        /** Validates and stores a food waste record. */
        public synchronized WasteRecord recordWaste(User actor, WasteRecord record)
            throws InvalidWasteRecordException, java.io.IOException, exception.StorageFullException {
        validateWasteSubmission(actor, record);

        if (wasteCount >= wasteRecords.length) {
            throw new exception.StorageFullException("Waste record storage is full.");
        }

        WasteRecord newRecord = new WasteRecord(
                "W-" + java.util.UUID.randomUUID(),
                actor.getUserId(),
                record.getDate(),
                record.getFoodCategory(),
                record.getLeftoverQuantity(),
                record.getWasteKg(),
                record.getReason());

        return storeWasteRecord(newRecord);
    }
}
