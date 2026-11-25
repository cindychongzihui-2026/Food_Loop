# FoodLoop — System Design
Draft v1 — team review required

React/Vite → Java HttpServer API → services → model arrays and UTF-8 text files. AIService alone calls an approved external AI provider. Java owns validation, permissions and calculations.

## Ownership
M1: authentication/admin; M2: food listings; M3: reservations/notifications/integration; M4: impact/AI. Each owns corresponding React pages and tests.

## Model contract
All fields private; constructors accept persisted fields in the order in DATA_FORMAT.md (except role, derived by subclass). Provide getters for every field except password credentials, and controlled updates through services. IDs are immutable Strings. Dates use LocalDateTime or LocalDate. Monetary values use integer cents (long), replacing the earlier proposed double prices to avoid rounding errors.

| Class | Fields beyond inherited fields | Methods beyond getters |
|---|---|---|
| abstract User | userId, name, email, passwordHash, active (boolean) | abstract String getRole(); void setName(String); void setActive(boolean) |
| Student extends User | matricNo | override getRole(): STUDENT |
| Cafeteria extends User | cafeteriaName, location | override getRole(): CAFETERIA |
| Admin extends User | none | override getRole(): ADMIN |
| FoodItem | foodId, cafeteriaId, foodName, description, category, originalPriceCents (long), discountedPriceCents (long), initialQuantity (int), availableQuantity (int), preparedAt (LocalDateTime), collectionDeadline (LocalDateTime), allergens, dietaryInfo, active (boolean) | boolean isExpired(); boolean isAvailable(); void reduceStock(int); void restoreStock(int) |
| Reservation | reservationId, studentId, foodId, cafeteriaId, quantity (int), originalUnitPriceCents (long), reservedUnitPriceCents (long), reservedAt (LocalDateTime), collectionDeadline (LocalDateTime), collectedAt (nullable LocalDateTime), status (ReservationStatus) | long getTotalPriceCents(); long calculateMoneySavedCents(); controlled status transitions |
| Notification | notificationId, userId, message, createdAt (LocalDateTime), read (boolean) | void markAsRead() |
| WasteRecord | recordId, cafeteriaId, date (LocalDate), foodCategory, leftoverQuantity (int), wasteKg (double), reason | getters |

Unspecified field types are String. ReservationStatus enum: RESERVED, COLLECTED, CANCELLED, EXPIRED.

```mermaid
classDiagram
User <|-- Student
User <|-- Cafeteria
User <|-- Admin
Cafeteria "1" -- "0..*" FoodItem
Student "1" -- "0..*" Reservation
FoodItem "1" -- "0..*" Reservation
User "1" -- "0..*" Notification
Cafeteria "1" -- "0..*" WasteRecord
```

## Service interfaces (proposed)
All service operations receive an authenticated User actor where permissions matter. Constructors receive dependencies from Main; never create separate copies of shared services.

- UserService: registerStudent(name,email,password,matricNo): Student; registerCafeteria(name,email,password,cafeteriaName,location): Cafeteria; login(email,password): String sessionToken; authenticate(token): User; logout(token): void; findById(id): User; updateProfile(actor,name): void; changePassword(actor,oldPassword,newPassword): void; listUsers(actor): User[]; setActive(actor,userId,active): void.
- FoodService: addFood(actor,FoodItem): FoodItem; updateFood(actor,foodId,FoodItem): FoodItem; deactivateFood(actor,foodId): void; findById(id): FoodItem; browse(query,category,sort): FoodItem[]; listOwned(actor): FoodItem[]; reduceStock(foodId,quantity): void; restoreStock(foodId,quantity): void (internal only).
- ReservationService(FoodService, NotificationService): reserve(actor,foodId,quantity): Reservation; cancel(actor,reservationId): Reservation; collect(actor,reservationId): Reservation; listFor(actor): Reservation[]; listCollected(): Reservation[] (internal only); expireDue(): void.
- NotificationService: add(userId,message): void; listFor(actor): Notification[]; markRead(actor,id): void.
- ImpactService(ReservationService): recordWaste(actor,WasteRecord): WasteRecord; listWaste(actor): WasteRecord[]; calculateImpact(actor): ImpactSummary. ImpactSummary fields: mealsRescued (long), moneySavedCents (long), recordedWasteKg (double; cafeteria/admin only).
- AIService(ImpactService): advise(actor): String; ReportService(ImpactService): generate(actor): String.

Each service uses a plain object array and count; proposed capacities users 500, foods 1000, reservations 2000, notifications 5000, waste records 2000. Return compact array copies. Implement load() and save() for each persistent service. Check capacity before mutation.

## Shared utilities
M1 FileManager and PasswordUtil (salted PBKDF2 hashes); M2 IDGenerator (UUID strings); M3 JsonUtil and ApiServer. JSON parsing must handle escaping; agree on lecturer-approved parser or implement a tested limited parser. Use session arrays, not collections, for session storage. Main creates one instance of each service and registers handlers. Use one serialized mutation lock across food/reservation operations. See DATA_FORMAT for persistence limitations.
