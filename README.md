# Campus Equipment Lending (Spring Boot Lab 02)

Spring Boot REST API for **Campus Equipment Lending**, managing campus lending desks (`LendingDeskProfile`) and individual physical equipment listings (`EquipmentItem`) with strict DTO boundaries, service-layer validation, JPA relationships, and custom JPQL queries backed by PostgreSQL.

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

## 2. API Endpoints & Examples

### LendingDeskProfile (`/api/profiles`)

| Method | Endpoint | Controller Method | Description | Status Codes |
|---|---|---|---|---|
| `POST` | `/api/profiles` | `create` | Create a lending desk profile | `201 Created`, `400 Bad Request`, `409 Conflict` |
| `GET` | `/api/profiles` | `findAll` | List all profiles (`[]` if none) | `200 OK` |
| `GET` | `/api/profiles/{id}` | `findById` | Get profile by ID | `200 OK`, `404 Not Found` |
| `PUT` | `/api/profiles/{id}` | `replace` | Replace full editable state | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/profiles/{id}` | `patch` | Partial update of supplied fields | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `GET` | `/api/profiles/search?tag={tag}` | `searchByTag` | Case-insensitive complete-tag search | `200 OK`, `400 Bad Request` |

### EquipmentItem (`/api/listings`)

| Method | Endpoint | Controller Method | Description | Status Codes |
|---|---|---|---|---|
| `POST` | `/api/listings` | `create` | Create an equipment listing | `201 Created`, `400 Bad Request`, `404 Not Found` (unknown `ownerId`) |
| `GET` | `/api/listings` | `findAll` | List all listings (`[]` if none) | `200 OK` |
| `GET` | `/api/listings/{id}` | `findById` | Get listing by ID | `200 OK`, `404 Not Found` |
| `PUT` | `/api/listings/{id}` | `replace` | Replace full editable state | `200 OK`, `400 Bad Request`, `404 Not Found` |
| `PATCH` | `/api/listings/{id}` | `patch` | Partial update of supplied fields | `200 OK`, `400 Bad Request`, `404 Not Found` |
| `GET` | `/api/listings/search?tag={tag}` | `searchByTag` | Case-insensitive complete-tag search | `200 OK`, `400 Bad Request` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | Listings for an existing desk | `200 OK`, `400 Bad Request`, `404 Not Found` (unknown owner) |

### Sample Walkthrough (`Media Lab Lending Desk` & `Camera CAM-014`)

1. **Create Lending Desk Profile:**
   ```json
   POST /api/profiles
   {
     "deskName": "Media Lab Lending Desk",
     "email": "media-desk@example.test",
     "equipmentSummary": "Camera and audio equipment",
     "tags": ["media"]
   }
   ```
   Returns `201 Created` with generated `id` (e.g. `1`).

2. **Create Equipment Listing under that Profile:**
   ```json
   POST /api/listings
   {
     "assetName": "Camera CAM-014",
     "description": "Mirrorless camera kit with battery and bag",
     "tags": ["camera"],
     "ownerId": 1
   }
   ```
   Returns `201 Created` with `ownerId: 1` and `ownerDeskName: "Media Lab Lending Desk"`.

3. **Search by Tag (Case-Insensitive Complete Tag Match):**
   - `GET /api/profiles/search?tag=MeDiA` -> returns `[Media Lab Lending Desk]`
   - `GET /api/listings/search?tag=CAMERA` -> returns `[Camera CAM-014]`
   - Partial tags (`?tag=med`, `?tag=cam`) return `200 OK` with `[]`.

4. **Retrieve Listings by Owner:**
   - `GET /api/listings/by-owner/1` -> returns `[Camera CAM-014]`
   - `GET /api/listings/by-owner/99999` -> returns `404 Not Found`

---

## 3. DTOs, Entities & PUT vs PATCH Decisions

### Entity Boundaries & Relationships
- JPA entities (`LendingDeskProfile`, `EquipmentItem` in `edu.sst.campusequipmentlending.entity`) never cross controller boundaries.
- `EquipmentItem.owner` is a `@ManyToOne(fetch = FetchType.LAZY, optional = false)` relationship referencing `LendingDeskProfile` (`owner_id` foreign key).
- Services map between entities and DTOs inside `@Transactional` boundaries and preserve generated entity IDs on updates.

### DTOs (`edu.sst.campusequipmentlending.dto`)
- **Profile DTOs:** `LendingDeskProfileCreateRequest`, `LendingDeskProfileReplaceRequest`, `LendingDeskProfilePatchRequest`, `LendingDeskProfileResponse`
- **Listing DTOs:** `EquipmentItemCreateRequest`, `EquipmentItemReplaceRequest`, `EquipmentItemPatchRequest`, `EquipmentItemResponse`

### PUT (`replace`) vs PATCH (`patch`) & Explicit `null` Handling
- **`PUT` (`ReplaceRequest`):** Replaces the full editable state of the resource while preserving its generated `id`. Required fields (`deskName`, `email`, `equipmentSummary` on profiles; `assetName`, `description`, `ownerId` on listings) must be valid and non-blank. Supplying `tags: null` or `tags: []` replaces the tag set with `[]`.
- **`PATCH` (`PatchRequest`):** Uses field-presence boolean flags (`*Set`) triggered inside each setter during JSON deserialization so omitted keys and explicit `null` values are distinguished:
  - **Omitted fields (`*Set == false`):** Left completely unchanged on the stored entity.
  - **Explicit `null` on required scalar fields** (`deskName`, `email`, `equipmentSummary`, `assetName`, `description`, `ownerId`): Rejected with **`400 Bad Request`**, since required domain fields cannot be cleared to `null`.
  - **Explicit `null` (or `[]`) on `tags`:** Clears the tag collection to `[]` while preserving all other fields. Any `null` or blank element inside a non-null `tags` list returns `400 Bad Request`.
- **Conflict & Existence Checks:**
  - `LendingDeskProfileRepository.findByEmailIgnoreCase` enforces case-insensitive email uniqueness (`409 Conflict` on create or when updating to an email owned by a different profile; keeping the profile's own email succeeds with `200 OK`).
  - `EquipmentItemService.findByOwnerId` verifies `lendingDeskProfileRepository.existsById(ownerId)` before calling `equipmentItemRepository.findByOwner_Id(ownerId)`, returning `404 Not Found` for an unknown owner and `200 OK` (`[]`) for an existing owner with zero listings.

---

## 4. Postman Collection

Import [`postman/CampusEquipmentLending.postman_collection.json`](postman/CampusEquipmentLending.postman_collection.json) into Postman to run all CRUD, walkthrough, PUT/PATCH, mixed-case tag search, and `400`/`404`/`409` checks.

---

## 5. Verification Results

### Automated Integration Tests (`.\mvnw.cmd test`)
Ran against an in-memory H2 database configured in PostgreSQL compatibility mode (`src/test/resources/application.properties`):
- **Result:** `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`)
- Covered scenarios in `CampusEquipmentLendingApiTests`:
  - Full sample walkthrough (`Media Lab Lending Desk` + `Camera CAM-014`), case-insensitive complete-tag search (`MeDiA`, `CAMERA`), non-matching partial tag (`med`, `cam` -> `[]`), and owner lookup (`/api/listings/by-owner/{ownerId}`).
  - Full CRUD, PUT vs PATCH field preservation, explicit `null` on `tags` vs explicit `null` on required fields (`400`), duplicate email (`409`), invalid inputs (`400`), and missing records (`404`).
  - Unknown owner checks on create/patch/by-owner (`404`) and existing owner with no listings (`200 []`).
  - Direct repository verification of `findDistinctByTag`, `findByEmailIgnoreCase`, and `findByOwner_Id`.

### Live PostgreSQL & Restart Persistence Verification
- **Status:** Pending local PostgreSQL database creation (`campus_equipment_lending`) and local credential configuration (`src/main/resources/application-local.properties` or `DB_*` environment variables).
