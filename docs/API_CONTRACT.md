# FoodLoop — API Contract
Draft v1 — agree before coding. Base URL http://localhost:8080/api. JSON UTF-8. All prices are integer cents. Protected requests send Authorization: Bearer <token>. Never trust a role or user ID supplied by the browser. Derive actor from token. Configure CORS for http://localhost:5173 and OPTIONS preflight.

Success: {"data": ...}. Errors: {"error":{"code":"INSUFFICIENT_STOCK","message":"Not enough stock"}}. HTTP 200 success, 201 creation, 400 invalid input, 401 unauthenticated, 403 forbidden, 404 missing record, 409 conflict, 500 storage/internal failure, 502 AI provider failure.

| Method and path | Request body/query | Response data | Owner |
|---|---|---|---|
| POST /auth/register | role,name,email,password,matricNo OR cafeteriaName,location | public user | M1 |
| POST /auth/login | email,password | token,user | M1 |
| POST /auth/logout | none | null | M1 |
| GET /users/me | none | public user | M1 |
| PATCH /users/me | name | public user | M1 |
| POST /users/me/password | oldPassword,newPassword | null | M1 |
| GET /admin/users | none | public user array | M1 |
| PATCH /admin/users/{id} | active | public user | M1 |
| GET /foods | query,category,sort | available food array | M2 |
| GET /foods/{id} | none | food | M2 |
| GET /cafeteria/foods | none | owned food array | M2 |
| POST /foods | foodName,description,category,originalPriceCents,discountedPriceCents,initialQuantity,preparedAt,collectionDeadline,allergens,dietaryInfo | food | M2 |
| PATCH /foods/{id} | editable listing fields | food | M2 |
| DELETE /foods/{id} | none | null (soft deactivate) | M2 |
| POST /reservations | foodId,quantity | reservation | M3 |
| GET /reservations | none | actor's reservations | M3 |
| POST /reservations/{id}/cancel | none | reservation | M3 |
| POST /reservations/{id}/collect | none | reservation | M3 |
| GET /notifications | none | notification array | M3 |
| PATCH /notifications/{id}/read | none | notification | M3 |
| GET /impact | none | ImpactSummary | M4 |
| GET /waste | none | scoped waste array | M4 |
| POST /waste | date,foodCategory,leftoverQuantity,wasteKg,reason | waste record | M4 |
| POST /ai/advice | none | advice string | M4 |
| GET /reports | none | report string | M4 |

Example POST /reservations: {"foodId":"F-example","quantity":3}
Response (201): {"data":{"reservationId":"R-example","foodId":"F-example","quantity":3,"totalPriceCents":1200,"status":"RESERVED"}}
Actual reservation response includes all public model fields. Use model field names from SYSTEM_DESIGN.md. Never return passwordHash. Use ISO dates, null for missing collectedAt. Sort values: priceAsc, priceDesc, deadlineAsc. Default deadlineAsc. IDs, stock, status, ownership and totals are generated/controlled by Java.
