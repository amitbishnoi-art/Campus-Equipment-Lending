# Campus Equipment Lending (Spring Boot / Lab 02)

- **Student Roll No.:** 10753
- **Student Email:** `amit.25bcs10753@sst.scaler.com`
- **Base Package:** `edu.sst.campusequipmentlending`
- **Application Name:** `Campus Equipment Lending`

---

## 1. Setup & Database Instructions

### Prerequisites
- Java 21+ (verified with OpenJDK 25)
- Maven 3.9+

### Database Configuration
The application uses an embedded file-based **H2 relational database** configured in `src/main/resources/application.properties` so records persist across application restarts with zero external database setup:

- **JDBC URL:** `jdbc:h2:file:./data/campus_equipment_lending;AUTO_SERVER=TRUE`
- **Username:** `sa`
- **Password:** *(empty)*
- **Hibernate DDL:** `update`
- **H2 Console:** enabled at `/h2-console`

### Run & Test
```bash
mvn spring-boot:run
```
Run the integration test suite:
```bash
mvn test
```

---

## 2. DTO Decisions & Update Semantics

Separate DTO records are defined in `edu.sst.campusequipmentlending.dto`:

- **LendingDeskProfile:**
  - `LendingDeskProfileCreateRequest(name, email, summary, tags)` — all fields required (`@NotBlank`, `@Email`, `@NotEmpty`).
  - `LendingDeskProfileReplaceRequest(name, email, summary, tags)` — `PUT` supplies the full editable state; generated `id` is preserved.
  - `LendingDeskProfilePatchRequest(name, email, summary, tags)` — `PATCH` updates only non-null supplied fields.
  - `LendingDeskProfileResponse(id, name, email, summary, tags)` — returned on all successful reads and writes.

- **EquipmentItem:**
  - `EquipmentItemCreateRequest(name, description, tags, ownerId)` — all fields required; verifies `ownerId` exists.
  - `EquipmentItemReplaceRequest(name, description, tags, ownerId)` — `PUT` supplies full editable state and verifies `ownerId` exists.
  - `EquipmentItemPatchRequest(name, description, tags, ownerId)` — `PATCH` updates only non-null supplied fields.
  - `EquipmentItemResponse(id, name, description, tags, ownerId)` — returned on all successful reads and writes.

### Explicit `null` Handling in `PATCH`
When a `PATCH` payload includes an explicit `null` for a field (e.g., `"description": null`), that field is treated as not supplied and the existing stored value is preserved. If a non-null string field is blank (`""` or whitespace) or `tags` is an empty set `[]`, the API returns `400 Bad Request`.

---

## 3. Endpoint Examples

### Lending Desk Profiles (`/api/profiles`)

- **Create (`POST /api/profiles` -> `201 Created`)**
  ```json
  {
    "name": "Media Lab Lending Desk",
    "email": "media-desk@example.test",
    "summary": "Camera and audio equipment",
    "tags": ["media"]
  }
  ```
- **List all (`GET /api/profiles` -> `200 OK`)**
- **Get by ID (`GET /api/profiles/{id}` -> `200 OK` / `404 Not Found`)**
- **Replace (`PUT /api/profiles/{id}` -> `200 OK`)**
- **Patch (`PATCH /api/profiles/{id}` -> `200 OK`)**
- **Search by tag (`GET /api/profiles/search?tag=MEDIA` -> `200 OK`, case-insensitive)**

### Equipment Items (`/api/listings`)

- **Create (`POST /api/listings` -> `201 Created`)**
  ```json
  {
    "name": "Camera CAM-014",
    "description": "Mirrorless camera kit with battery and bag",
    "tags": ["camera"],
    "ownerId": 1
  }
  ```
- **List all (`GET /api/listings` -> `200 OK`)**
- **Get by ID (`GET /api/listings/{id}` -> `200 OK` / `404 Not Found`)**
- **Replace (`PUT /api/listings/{id}` -> `200 OK`)**
- **Patch (`PATCH /api/listings/{id}` -> `200 OK`)**
- **Search by tag (`GET /api/listings/search?tag=CaMeRa` -> `200 OK`, case-insensitive)**
- **List by owner (`GET /api/listings/by-owner/{ownerId}` -> `200 OK` / `404 Not Found` if owner missing)**

---

## 4. Verification Results

Verified with `mvn test` (`CampusEquipmentLendingApplicationTests#fullLab02WalkthroughAndEdgeCases` — `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0`):
- Created `Media Lab Lending Desk` (`201 Created`), verified duplicate email returns `409 Conflict`, and invalid input returns `400 Bad Request`.
- Created `Camera CAM-014` under the profile (`201 Created`), and verified missing `ownerId` returns `404 Not Found`.
- Verified mixed-case tag search (`MEDIA`, `CaMeRa`) returns matching records once, and unmatched tags return `[]` (`200 OK`).
- Verified `GET /api/listings/by-owner/{ownerId}` returns the owner's items and returns `404 Not Found` for an unknown owner.
- Verified `PUT` replaces the full editable state and `PATCH` with explicit `null` fields preserves existing values.

See `postman_collection.json` in the repository root for the ready-to-import Postman request collection.
