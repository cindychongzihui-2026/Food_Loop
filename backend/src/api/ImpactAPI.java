package api;

import exception.InvalidWasteRecordException;
import model.User;
import model.WasteRecord;
import service.ImpactService;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class ImpactAPI {
    private final ImpactService impactService;

    public ImpactAPI(ImpactService impactService) {
        this.impactService = impactService;
    }

    public WasteRecord[] listWaste(User actor) {
        return impactService.listWaste(actor);
    }

    public WasteRecord createWaste(User actor, String date, String category,
            int portions, double wasteKg, String reason)
            throws InvalidWasteRecordException, IOException {
        LocalDate recordDate;
        try {
            recordDate = date == null ? null : LocalDate.parse(date);
        } catch (DateTimeParseException error) {
            throw new InvalidWasteRecordException("Use YYYY-MM-DD for the waste record date.");
        }

        WasteRecord record = new WasteRecord(
                "", "", recordDate, category, portions, wasteKg, reason);
        return impactService.recordWaste(actor, record);
    }
}