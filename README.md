# DevConnect

DevConnect is a Spring Boot REST API for connecting developers and software projects. It manages developer profiles, skills, project ownership, project tech stacks, and project team memberships backed by PostgreSQL and Spring Data JPA.

## Group & Package Information

- **Maven Group ID:** `com.devconnect`
- **Maven Artifact ID:** `DevConnect`
- **Base Package:** `com.devconnect.DevConnect`
- **Packages:**
  - `com.devconnect.DevConnect.controller` — REST controllers (`HealthController`, `DeveloperController`, `ProjectController`)
  - `com.devconnect.DevConnect.dto.developer` — Developer request/response DTOs
  - `com.devconnect.DevConnect.dto.project` — Project and project member request/response DTOs
  - `com.devconnect.DevConnect.exception` — Custom exceptions and `@RestControllerAdvice` global error handler
  - `com.devconnect.DevConnect.model` — JPA entities (`Developer`, `Project`, `Skill`, `ProjectMember`, `ProjectMemberRole`)
  - `com.devconnect.DevConnect.repository` — Spring Data JPA repositories
  - `com.devconnect.DevConnect.service` & `com.devconnect.DevConnect.service.Impl` — Business logic and transaction boundaries

## Requirements

- **Java:** 17+
- **Maven:** Included via Maven Wrapper (`./mvnw` or `mvnw.cmd`, Maven 3.10.0)
- **Spring Boot:** 4.1.2
- **Database:** PostgreSQL (15+ recommended)

## PostgreSQL Setup

1. Ensure PostgreSQL is running locally on port `5432` (or your configured host/port).
2. Create a database and database user (example SQL):

```sql
CREATE DATABASE devconnect;
CREATE USER <your_db_user> WITH PASSWORD '<your_db_password>';
GRANT ALL PRIVILEGES ON DATABASE devconnect TO <your_db_user>;
\c devconnect
GRANT ALL ON SCHEMA public TO <your_db_user>;
```

3. Hibernate runs with `spring.jpa.hibernate.ddl-auto=update`, so tables (`developers`, `projects`, `skills`, `developer_skills`, `project_tech_stack`, `project_members`) are created/updated automatically on startup.

## Environment Variables

No database credentials are hardcoded in `src/main/resources/application.properties`. Configure them via shell environment variables or a gitignored `.env` file in the repository root:

| Variable | Required | Default | Description |
| :--- | :--- | :--- | :--- |
| `DB_URL` | No | `jdbc:postgresql://localhost:5432/devconnect` | PostgreSQL JDBC URL |
| `DB_USERNAME` | **Yes** | — | PostgreSQL username |
| `DB_PASSWORD` | **Yes** | — | PostgreSQL password |
| `SERVER_PORT` | No | `8080` | HTTP server port |
| `JPA_SHOW_SQL` | No | `true` | Enable Hibernate SQL logging |

### Example `.env` (do not commit)

```properties
DB_URL=jdbc:postgresql://localhost:5432/devconnect
DB_USERNAME=<your_db_user>
DB_PASSWORD=<your_db_password>
SERVER_PORT=8080
```

## Running the Application

### PowerShell (Windows)

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/devconnect"
$env:DB_USERNAME="<your_db_user>"
$env:DB_PASSWORD="<your_db_password>"
.\mvnw.cmd spring-boot:run
```

### Bash (Linux/macOS)

```bash
export DB_URL="jdbc:postgresql://localhost:5432/devconnect"
export DB_USERNAME="<your_db_user>"
export DB_PASSWORD="<your_db_password>"
./mvnw spring-boot:run
```

## Implemented Endpoints

### Health & Status
- `GET /health` — Plain text liveness check
- `GET /api/v1/status` — JSON application status

### Developers (`/api/v1/developers`)
- `POST /api/v1/developers` — Create a developer (`201 Created`)
- `GET /api/v1/developers` — List all developers (`200 OK`)
- `GET /api/v1/developers/{id}` — Get developer by ID (`200 OK`, `404 Not Found`)
- `PUT /api/v1/developers/{id}` — Full replacement of developer (`200 OK`, `404 Not Found`, `409 Conflict`)
- `PATCH /api/v1/developers/{id}` — Partial update of developer (`200 OK`, `404 Not Found`, `409 Conflict`)
- `GET /api/v1/developers/search?skill={skill}` — Search developers by skill name (case-insensitive), with optional `name` substring filter and `count` limit (`200 OK`, `400 Bad Request`)

### Projects (`/api/v1/projects`)
- `POST /api/v1/projects` — Create a project with an existing owner developer (`201 Created`, `404 Not Found`)
- `GET /api/v1/projects` — List all projects (`200 OK`)
- `GET /api/v1/projects/{id}` — Get project by ID (`200 OK`, `404 Not Found`)
- `PUT /api/v1/projects/{id}` — Full replacement of project (`200 OK`, `404 Not Found`)
- `PATCH /api/v1/projects/{id}` — Partial update of project (`200 OK`, `404 Not Found`)
- `GET /api/v1/projects/search?skill={skill}` — Search projects by tech stack skill name (case-insensitive) (`200 OK`, `400 Bad Request`)
- `GET /api/v1/projects/developers/{id}` — List distinct projects where the developer is the owner or an enrolled member (`200 OK`, `404 Not Found`)

## PATCH vs. PUT Semantics

- **`PUT` (Full Replacement):** Every required field must be supplied. Optional fields (`githubUrl`, `linkedInUrl`, `skills`, `techStack`, and non-owner `members`) are replaced completely—omitting them or passing `null` clears them (for `Project`, the owner always retains `OWNER` membership).
- **`PATCH` (Partial Update):** Only non-null supplied fields are applied. **Both omitted JSON fields and explicit `null` values leave the existing stored value unchanged.** Empty/whitespace-only strings for non-optional text fields (`name`, `email`, `bio`, `projectTitle`, `description`) are rejected with `400 Bad Request`. To clear optional fields, use `PUT`.

## Request & Response DTOs

### Developer DTOs

#### `CreateDeveloperRequestDTO` / `UpdateDeveloperRequestDTO`
| Field | Type | Validation |
| :--- | :--- | :--- |
| `name` | `String` | Required (`@NotBlank`), 2–100 chars |
| `email` | `String` | Required (`@NotBlank`), valid `@Email`, max 255 chars |
| `phoneNumber` | `String` | Required (`@NotBlank`), E.164 format (`^\+[1-9]\d{6,14}$`), 8–16 chars |
| `bio` | `String` | Required (`@NotBlank`), max 2000 chars |
| `githubUrl` | `String` | Optional, valid `@URL` |
| `linkedInUrl` | `String` | Optional, valid `@URL` |
| `yearsOfExperience` | `Double` | Required (`@NotNull`), 0–60 |
| `skills` | `List<String>` | Optional; each entry `@NotBlank`, max 100 chars |

#### `PatchDeveloperRequestDTO`
Same fields as above, all optional; any provided non-null field is validated and updated.

#### `DeveloperResponseDTO`
| Field | Type | Notes |
| :--- | :--- | :--- |
| `id` | `Long` | Server-generated ID |
| `name` | `String` | Developer name |
| `email` | `String` | Developer email |
| `bio` | `String` | Developer bio |
| `yearsOfExperience` | `Double` | Years of experience |
| `githubUrl` | `String` | GitHub profile URL |
| `linkedinUrl` | `String` | LinkedIn profile URL |
| `skills` | `List<String>` | Sorted unique skill names |
| `activeProjectCount` | `int` | Count of projects owned |
| `createdAt` | `LocalDateTime` | Server-controlled creation timestamp |
| `updatedAt` | `LocalDateTime` | Server-controlled last update timestamp |

### Project DTOs

#### `CreateProjectRequestDTO` / `UpdateProjectRequestDTO`
| Field | Type | Validation |
| :--- | :--- | :--- |
| `projectTitle` | `String` | Required (`@NotBlank`), 2–150 chars |
| `description` | `String` | Required (`@NotBlank`), max 2000 chars |
| `ownerId` | `Long` | Required (`@NotNull`, `@Positive`); must reference an existing developer |
| `githubUrl` | `String` | Optional, valid `@URL` |
| `techStack` | `List<String>` | Optional; each entry `@NotBlank`, max 100 chars |
| `members` | `List<ProjectMemberRequestDTO>` | Optional; each has `developerId` (`@NotNull`, `@Positive`) and `role` (`OWNER`, `ADMIN`, `MENTOR`, `CONTRIBUTOR`) |

#### `PatchProjectRequestDTO`
Same fields as above, all optional; any provided non-null field is validated and applied.

#### `ProjectResponseDTO`
| Field | Type | Notes |
| :--- | :--- | :--- |
| `id` | `Long` | Server-generated ID |
| `projectTitle` | `String` | Project title |
| `description` | `String` | Project description |
| `githubUrl` | `String` | Repository URL |
| `ownerId` | `Long` | Owner developer ID |
| `ownerName` | `String` | Owner developer name |
| `techStack` | `List<String>` | Sorted unique tech stack skill names |
| `members` | `List<ProjectMemberResponseDTO>` | Enrolled members (`developerId`, `developerName`, `role`, `joinedAt`) |
| `createdAt` | `LocalDateTime` | Server-controlled creation timestamp |

## Example Requests

### Create Developer
```bash
curl -X POST http://localhost:8080/api/v1/developers \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Ada Lovelace",
    "email": "ada@devconnect.io",
    "phoneNumber": "+14155550101",
    "bio": "Backend engineer specializing in distributed systems",
    "githubUrl": "https://github.com/adalovelace",
    "linkedInUrl": "https://linkedin.com/in/adalovelace",
    "yearsOfExperience": 5.5,
    "skills": ["Java", "Spring Boot", "PostgreSQL"]
  }'
```

### Partial Update Developer (PATCH)
```bash
curl -X PATCH http://localhost:8080/api/v1/developers/1 \
  -H "Content-Type: application/json" \
  -d '{
    "yearsOfExperience": 6.0,
    "skills": ["Java", "Spring Boot", "Docker"]
  }'
```

### Create Project
```bash
curl -X POST http://localhost:8080/api/v1/projects \
  -H "Content-Type: application/json" \
  -d '{
    "projectTitle": "DevConnect Core",
    "description": "Developer collaboration platform backend",
    "ownerId": 1,
    "githubUrl": "https://github.com/devconnect/core",
    "techStack": ["Java", "Spring Boot", "PostgreSQL"],
    "members": [
      { "developerId": 2, "role": "CONTRIBUTOR" }
    ]
  }'
```

## Error Responses

All errors return a consistent JSON structure:

```json
{
  "timestamp": "2026-12-11T15:10:00.123",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/developers",
  "fieldErrors": {
    "email": "Email must be a valid email address."
  }
}
```

- `400 Bad Request` — Validation errors (`fieldErrors`), malformed JSON, invalid enum values, missing/blank search query parameter
- `404 Not Found` — Unknown developer or project ID
- `409 Conflict` — Duplicate developer email or phone number

## Testing Instructions

Unit and controller tests run without a database; `@SpringBootTest` (`DevConnectApplicationTests`) connects to PostgreSQL using your environment variables:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/devconnect"
$env:DB_USERNAME="<your_db_user>"
$env:DB_PASSWORD="<your_db_password>"
.\mvnw.cmd test
```

A Postman collection is also included at [`postman/DevConnect.postman_collection.json`](postman/DevConnect.postman_collection.json).

### Manual API Testing Checklist
1. `POST /api/v1/developers` → `201 Created` with `id`, `createdAt`, `updatedAt`, `yearsOfExperience`, `skills`, `activeProjectCount: 0`.
2. `POST /api/v1/developers` with same email or phone → `409 Conflict`.
3. `POST /api/v1/developers` with invalid email/phone/URL → `400 Bad Request` with `fieldErrors`.
4. `GET /api/v1/developers` & `GET /api/v1/developers/{id}` → `200 OK`; unknown ID → `404 Not Found`.
5. `PUT /api/v1/developers/{id}` & `PATCH /api/v1/developers/{id}` → `200 OK`; verify omitted fields in PATCH remain unchanged.
6. `GET /api/v1/developers/search?skill=java` → `200 OK` matching developers.
7. `POST /api/v1/projects` with valid `ownerId` (and optional `members`) → `201 Created`; unknown `ownerId` → `404 Not Found`.
8. `GET /api/v1/projects` & `GET /api/v1/projects/{id}` → `200 OK`; unknown ID → `404 Not Found`.
9. `PUT /api/v1/projects/{id}` & `PATCH /api/v1/projects/{id}` → `200 OK`.
10. `GET /api/v1/projects/search?skill=spring%20boot` → `200 OK`.
11. `GET /api/v1/projects/developers/{id}` → `200 OK` without duplicate projects when developer is both owner and `ProjectMember`.
12. Restart the application and re-fetch `GET /api/v1/developers` and `GET /api/v1/projects` to verify PostgreSQL persistence.

## Known Limitations & Scope Notes

- `DELETE` endpoints for developers and projects are not included in this assignment scope.
- Collection endpoints (`GET /api/v1/developers`, `GET /api/v1/projects`) return full lists without pagination.
- Newly auto-created `Skill` entries from string names default `category` to `"General"`.
- In `PATCH` endpoints, explicit `null` values are treated identically to omitted fields and do not clear existing values; use `PUT` to clear optional fields.
- `DeveloperPrimaryKey` remains in `com.devconnect.DevConnect.model` as an unused legacy class from the starter repository.
