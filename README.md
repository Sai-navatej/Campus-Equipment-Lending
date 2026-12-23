# Campus Equipment Lending (Spring Boot Lab 02 & Lab 03)

Spring Boot REST API for **Campus Equipment Lending**, managing campus lending desks (`LendingDeskProfile`) and individual physical equipment listings (`EquipmentItem`) with Jakarta Bean Validation, database-level pagination, custom exceptions, and centralized `@RestControllerAdvice` error handling backed by PostgreSQL.

- **Application Name:** `Campus Equipment Lending`
- **Base Package:** `edu.sst.campusequipmentlending`
- **Entry Point:** `edu.sst.campusequipmentlending.CampusEquipmentLendingApplication`

---

## 1. Local Setup & Database Instructions

### Prerequisites
- Java 17+ (verified on Java 21)
- Maven Wrapper (`./mvnw` or `mvnw.cmd`)
- PostgreSQL running locally on `localhost:5432`

### Database Configuration (No Hardcoded Credentials)
`src/main/resources/application.properties` does not hardcode credentials. It reads from environment variables or an optional gitignored `src/main/resources/application-local.properties` file.

1. Create the PostgreSQL role and database as `postgres`:
   ```sql
   CREATE USER campus_lending WITH PASSWORD '<your_local_password>';
   CREATE DATABASE campus_equipment_lending OWNER campus_lending;
   ```

2. Supply credentials locally using **either** option:
   - **Option A — Environment Variables (PowerShell):**
     ```powershell
     $env:DB_URL="jdbc:postgresql://localhost:5432/campus_equipment_lending"
     $env:DB_USERNAME="campus_lending"
     $env:DB_PASSWORD="<your_local_password>"
     .\mvnw.cmd spring-boot:run
     ```
   - **Option B — Gitignored Local Override File:**
     Copy `src/main/resources/application-local.properties.example` to `src/main/resources/application-local.properties` (gitignored) and set your password:
     ```properties
     spring.datasource.url=jdbc:postgresql://localhost:5432/campus_equipment_lending
     spring.datasource.username=campus_lending
     spring.datasource.password=<your_local_password>
     ```
     Then start the application:
     ```powershell
     .\mvnw.cmd spring-boot:run
     ```

The API runs on `http://localhost:8080`.

---

## 2. API Endpoints & Pagination

All five collection routes paginate in the database (`Pageable`, sorted by `id` ascending) and return `LendingDeskProfilePageResponse` or `EquipmentItemPageResponse` with JSON properties: `content`, `page`, `size`, `totalElements`, `totalPages`, `first`, `last`.

- `page`: zero-based index (`default = 0`, `min = 0`)
- `size`: page size (`default = 10`, `min = 1`, `max = 100`)
- Out-of-range pages return `200 OK` with `content: []` and accurate totals.
- No matches return `200 OK` with `content: []`, `totalElements: 0`, `totalPages: 0`, `first: true`, `last: true`.

### LendingDeskProfile (`/api/profiles`)

| Method | Endpoint | Controller Method | Validation | Response / Status Codes |
|---|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `@Valid` `LendingDeskProfileCreateRequest` | `201 Created` (`LendingDeskProfileResponse`), `400`, `409` |
| `GET` | `/api/profiles` | `findAll` | `page` (`>= 0`), `size` (`1..100`) | `200 OK` (`LendingDeskProfilePageResponse`), `400` |
| `GET` | `/api/profiles/{id}` | `findById` | `@Positive id` | `200 OK` (`LendingDeskProfileResponse`), `400`, `404` |
| `PUT` | `/api/profiles/{id}` | `replace` | `@Positive id` + `@Valid` `ReplaceRequest` | `200 OK` (`LendingDeskProfileResponse`), `400`, `404`, `409` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `@Positive id` + `@Valid` `PatchRequest` | `200 OK` (`LendingDeskProfileResponse`), `400`, `404`, `409` |
| `GET` | `/api/profiles/search?tag={tag}` | `searchByTag` | `tag` (1..40 trimmed), `page`, `size` | `200 OK` (`LendingDeskProfilePageResponse`), `400` |

### EquipmentItem (`/api/listings`)

| Method | Endpoint | Controller Method | Validation | Response / Status Codes |
|---|---|---|---|---|
| `POST` | `/api/listings` | `create` | `@Valid` `EquipmentItemCreateRequest` | `201 Created` (`EquipmentItemResponse`), `400`, `404` |
| `GET` | `/api/listings` | `findAll` | `page` (`>= 0`), `size` (`1..100`) | `200 OK` (`EquipmentItemPageResponse`), `400` |
| `GET` | `/api/listings/{id}` | `findById` | `@Positive id` | `200 OK` (`EquipmentItemResponse`), `400`, `404` |
| `PUT` | `/api/listings/{id}` | `replace` | `@Positive id` + `@Valid` `ReplaceRequest` | `200 OK` (`EquipmentItemResponse`), `400`, `404` |
| `PATCH` | `/api/listings/{id}` | `patch` | `@Positive id` + `@Valid` `PatchRequest` | `200 OK` (`EquipmentItemResponse`), `400`, `404` |
| `GET` | `/api/listings/search?tag={tag}` | `searchByTag` | `tag` (1..40 trimmed), `page`, `size` | `200 OK` (`EquipmentItemPageResponse`), `400` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `@Positive ownerId`, `page`, `size` | `200 OK` (`EquipmentItemPageResponse`), `400`, `404` |

---

## 3. Validation Rules, DTOs & PATCH Behaviour

### Field Validation Rules (`CreateRequest`, `ReplaceRequest`, `PatchRequest`)
- **Desk Name / Asset Name:** Required, non-blank, `2..100` characters after trimming (`@TrimmedLength`).
- **Contact Email:** Required, valid email format, max `254` characters, unique case-insensitively.
- **Equipment Summary / Description:** Required, non-blank, `5..1000` characters after trimming.
- **Tags:** Array required (`@NotNull`), `0..10` tags (`@Size(max = 10)`), each tag non-blank and `1..40` characters after trimming.
- **Owner ID:** Required positive integer (`@NotNull`, `@Positive`) referencing an existing `LendingDeskProfile`.

### PUT vs PATCH & Explicit `null` Handling
- **`PUT` (`ReplaceRequest`):** Full replacement of all editable fields while preserving generated `id`.
- **`PATCH` (`PatchRequest`):** Uses setter presence flags (`*Set`) plus `@ValidProfilePatch` / `@ValidEquipmentItemPatch`:
  - **Omitted fields (`*Set == false`):** Left unchanged. An empty `{}` PATCH body is a valid no-op (`200 OK`).
  - **Explicit `null` on any field** (`deskName`, `email`, `equipmentSummary`, `assetName`, `description`, `tags`, `ownerId`): Rejected with **`400 Bad Request`** and field error details in `errors` before any data changes.
  - **Empty array `{"tags": []}`:** Clears stored tags to `[]` while preserving all other fields.

---

## 4. Custom Exceptions & Centralized Error Handling

All exceptions in `edu.sst.campusequipmentlending.exception` are handled by `GlobalExceptionHandler` (`@RestControllerAdvice`), returning `ErrorResponse(status, message, path, errors)`:

| Exception / Error | HTTP | Handler Method |
|---|---|---|
| `LendingDeskProfileNotFoundException` | `404` | `handleLendingDeskProfileNotFound` |
| `EquipmentItemNotFoundException` | `404` | `handleEquipmentItemNotFound` |
| `DuplicateLendingDeskProfileEmailException` | `409` | `handleDuplicateLendingDeskProfileEmail` |
| `InvalidRequestException` | `400` | `handleInvalidRequest` |
| `MethodArgumentNotValidException` | `400` | `handleBodyValidation` (includes field details in `errors`) |
| `ConstraintViolationException` / `HandlerMethodValidationException` | `400` | `handleParameterValidation` (includes parameter details in `errors`) |
| `HttpMessageNotReadableException` / `MethodArgumentTypeMismatchException` / `MissingServletRequestParameterException` | `400` | `handleMalformedRequest` |
| `HttpRequestMethodNotSupportedException`, `HttpMediaTypeNotSupportedException`, etc. | `405`, `415`, ... | `handleFrameworkHttpErrors` |
| `Exception` | `500` | `catchAll` (logs cause server-side; returns `"Internal server error"` with `{}` `errors`) |

---

## 5. Postman Collection & Verification

- Import [`postman/CampusEquipmentLending.postman_collection.json`](postman/CampusEquipmentLending.postman_collection.json) for all CRUD, pagination, tag search, and error test requests.
- Automated integration tests live in [`src/test/java/edu/sst/campusequipmentlending/CampusEquipmentLendingApiTests.java`](src/test/java/edu/sst/campusequipmentlending/CampusEquipmentLendingApiTests.java) and run via `.\mvnw.cmd test`.
