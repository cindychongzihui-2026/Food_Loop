# FoodLoop — Business Rules
Draft v1 — team approval required.

## Accounts (M1)
Unique normalized email; validate required fields; public registration only STUDENT or CAFETERIA. Admin provisioned locally, never public registration. Verify passwords securely; reject inactive accounts on every protected request. Enforce ownership and role in Java.

## Food (M2)
Only owning cafeteria can create/update/deactivate listings. Positive initial quantity, nonnegative prices, discounted price <= original price. Preparation time cannot be in future; collection deadline must be future and after preparation. Cafeteria must confirm food is safe to distribute and disclose allergens. Deadline is not a guarantee of safety. Hide expired, inactive and out-of-stock listings. Soft delete preserves reservation history. For MVP, freeze quantity and deadline edits after creation; do not deactivate while pending reservations exist. Price edits never alter existing reservations.

## Reservations (M3)
Only active students reserve; quantity positive and <= stock; listing active and unexpired. Validate capacity and all conditions before mutation. Decrement stock and save reservation together. Snapshot prices, cafeteria and deadline. Status starts RESERVED; transitions only to COLLECTED, CANCELLED or EXPIRED. Student owner can cancel before deadline; restore stock once if listing remains eligible. Owning cafeteria alone confirms collection before deadline. Expired reservations never restore sellable stock. Run expiry checks at startup and before relevant requests. No double collection or cancellation. Notifications are best-effort; notification failure must not cause duplicate reservations. No online payments in MVP.

## Impact and AI (M4)
Count only COLLECTED quantities as rescued meals (one portion = one meal for MVP). Money saved = quantity * (originalUnitPriceCents - reservedUnitPriceCents). Scope student to own reservations, cafeteria to own listings, admin to all. Recorded waste kg is measured/entered waste, not automatically avoided waste. Do not claim kg rescued without a documented portion-weight estimate. Waste records require nonnegative finite values and valid dates. AI receives aggregate non-personal waste data, returns advisory suggestions only, and cannot change stock or records. API key server-side environment variable; confirm provider permission/availability before implementation.

## Exceptions and tests
M1 DuplicateUserException, InvalidLoginException; M2 InvalidFoodException, ExpiredFoodException; M3 InsufficientStockException, InvalidQuantityException, InvalidReservationException; M4 InvalidWasteRecordException, AIServiceException; shared StorageFullException. Throw in service, catch in API, return appropriate HTTP error. Test valid flows, every custom exception, unauthorized access, full arrays, simultaneous reservations, cancellation, double collection, expiry and restart persistence. Each member documents and demonstrates their own work.
