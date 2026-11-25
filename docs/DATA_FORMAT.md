# FoodLoop — Data Format
Draft v1. Store files under backend/data. Run Java with backend as working directory once shared runner is ready. UTF-8, one record per line, pipe delimiter, no header. Reject pipe, CR and LF in user-entered fields for this simple format. Use split("\\|", -1) to preserve empty fields. ISO LocalDateTime and LocalDate; empty collectedAt means null. Boolean true/false; integer cents for prices.

## Field order
- users.txt: userId|role|name|email|passwordHash|active|matricNo|cafeteriaName|location (unused role fields empty)
- foods.txt: foodId|cafeteriaId|foodName|description|category|originalPriceCents|discountedPriceCents|initialQuantity|availableQuantity|preparedAt|collectionDeadline|allergens|dietaryInfo|active
- reservations.txt: reservationId|studentId|foodId|cafeteriaId|quantity|originalUnitPriceCents|reservedUnitPriceCents|reservedAt|collectionDeadline|collectedAt|status
- notifications.txt: notificationId|userId|message|createdAt|read
- waste_records.txt: recordId|cafeteriaId|date|foodCategory|leftoverQuantity|wasteKg|reason
- reports.txt: optional export, not authoritative storage; reports can be regenerated.

## Persistence rules
Create missing files on first run. Load users, foods, reservations, notifications, waste records in that order. Validate field count, types, capacity, unique IDs and references. Report malformed records explicitly; do not silently overwrite corrupted data. Save after successful mutations using temporary files and replacement. Use a shared lock for reservation and stock changes; stage both file writes and handle failures with rollback/recovery. Individual atomic file replacements do not guarantee a multi-file transaction; test failure and restart scenarios. A crash-recovery journal is recommended if time permits. Never claim full crash safety without testing.

Use fake demo records only in Git. Do not commit real credentials, session tokens, API keys or personal data. PasswordHash contains a salted password verifier, never plaintext. Sessions are memory-only and expire on restart. Each teammate uses local test data.
