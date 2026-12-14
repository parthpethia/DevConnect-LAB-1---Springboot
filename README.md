# DevConnect — Spring Boot Lab 01 (Group C)

Backend REST API for **DevConnect**, a developer networking and project collaboration platform built with Spring Boot, Spring Data JPA, and PostgreSQL.

---

## A. Project Overview

DevConnect enables developers to create and maintain technical profiles and collaborate on software projects. Lab 01 implements two core modules:

- **Developer Module (`/api/v1/developers`)**: Manages developer profiles (contact details, bio, city, experience, social links, and skills) with uniqueness enforcement on email and phone number and case-insensitive skill search.
- **Project Module (`/api/v1/projects`)**: Manages software projects linked to an owning developer, project tech stacks (`Skill`), and project membership (`ProjectMember`), supporting skill-based search and developer-associated project lookups.

All API endpoints accept and return dedicated request and response DTOs; JPA entities are never exposed directly over HTTP.

---

## B. Group Information

- **Group Name:** `DevConnectGroupC`
- **Batch:** `C`
- **Group Members:** *Not recorded in project files or Git metadata (the repository currently contains only the starter commit author `ayushsharmasst`). Add your group member names here before submission if required.*

---

## C. Technology Stack

| Component | Version / Technology |
| :--- | :--- |
| Language | Java 17 (`<java.version>17</java.version>`) |
| Framework | Spring Boot `4.1.2` (`spring-boot-starter-parent`) |
| Web Layer | Spring Web MVC (`spring-boot-starter-webmvc`) |
| Validation | Jakarta Bean Validation (`spring-boot-starter-validation`) |
| Persistence | Spring Data JPA & Hibernate ORM (`spring-boot-starter-data-jpa`) |
| Database | PostgreSQL (`org.postgresql:postgresql`, verified on PostgreSQL 16) |
| Build Tool | Maven Wrapper `3.3.4` (Apache Maven `3.10.0`) |
| Testing | JUnit 5, Mockito, Spring MockMvc (`@WebMvcTest`), `@SpringBootTest` (`spring-boot-starter-webmvc-test`) |

---

## D. Prerequisites

- **Java:** JDK 17 or newer installed and available on `PATH` (compiled with `--release 17`).
- **PostgreSQL:** PostgreSQL 16 running on `localhost:5432` (with `psql` CLI for initial setup).
- **Maven:** No global Maven installation is required; use the included Maven Wrapper (`.\mvnw.cmd`).

---

## E. Database Setup

1. **Install and start PostgreSQL 16** (if not already running). On Windows, confirm the service and port:
   ```powershell
   Get-Service -Name "postgresql-x64-16"
   Test-NetConnection -ComputerName localhost -Port 5432
   ```

2. **Create the application role and database** (without dropping or overwriting any existing database). Connect as the `postgres` superuser using `psql`:
   ```powershell
   & "C:\Program Files\PostgreSQL\16\bin\psql.exe" -h localhost -p 5432 -U postgres
   ```
   Run the following SQL statements, replacing `<your_password>` with the password you configure locally:
   ```sql
   CREATE ROLE devconnect_c WITH LOGIN PASSWORD '<your_password>';
   CREATE DATABASE devconnectc OWNER devconnect_c;
   GRANT ALL PRIVILEGES ON DATABASE devconnectc TO devconnect_c;
   \c devconnectc
   GRANT ALL ON SCHEMA public TO devconnect_c;
   ```

3. **Configure credentials safely:**
   `src/main/resources/application.properties` configures:
   - `spring.datasource.url=jdbc:postgresql://localhost:5432/devconnectc`
   - `spring.datasource.username=devconnect_c`
   - `spring.jpa.hibernate.ddl-auto=update`

   Ensure your local `spring.datasource.password` matches the role password in PostgreSQL. Avoid committing personal or production credentials to version control; for shared environments, override via environment variables (for example `SPRING_DATASOURCE_PASSWORD`).

4. **Verify database connectivity:**
   ```powershell
   & "C:\Program Files\PostgreSQL\16\bin\psql.exe" -h localhost -p 5432 -U devconnect_c -d devconnectc -c "SELECT current_database(), current_user;"
   ```

---

## F. Running the Application

Run all commands from the project root directory (`DevConnectGroupC`) in PowerShell:

- **Run all tests:**
  ```powershell
  .\mvnw.cmd clean test
  ```

- **Build the application JAR:**
  ```powershell
  .\mvnw.cmd clean package
  ```

- **Start the application:**
  ```powershell
  .\mvnw.cmd spring-boot:run
  ```
  The server listens on `http://localhost:8080`. Verify startup with:
  - `GET http://localhost:8080/health`
  - `GET http://localhost:8080/api/v1/status`

---

## G. Database Schema

Hibernate (`spring.jpa.hibernate.ddl-auto=update`) generates and maintains six PostgreSQL tables:

| Table | Purpose | Key Constraints & Relationships |
| :--- | :--- | :--- |
| `developers` | Stores developer profiles | PK `id`; unique `email` and `phone_number`; non-null `name`, `bio` (`varchar(1000)`), `email`, `phone_number`; `created_at`, `updated_at` |
| `projects` | Stores software projects | PK `project_id`; non-null `project_title`, `project_description` (`varchar(2000)`); FK `owner_id` references `developers(id)` (`@ManyToOne`); `created_at` |
| `skills` | Normalized catalog of skills | PK `id`; unique non-null `name`; optional `category` |
| `developer_skills` | Join table for developer skills | `@ManyToMany` between `developers(id)` and `skills(id)` |
| `project_tech_stack` | Join table for project tech stacks | `@ManyToMany` between `projects(project_id)` and `skills(id)` |
| `project_members` | Tracks project membership & roles | PK `id`; FK `developer_id` -> `developers(id)`; FK `project_id` -> `projects(project_id)`; unique `(developer_id, project_id)`; `role` check constraint (`ADMIN`, `MENTOR`, `MEMBER`); `joined_at` |

### Relationship Summary

- **Ownership:** Each `Project` has one mandatory `projectOwner` (`owner_id` -> `developers.id`), and a `Developer` can own many projects (`ownedProjects`).
- **Developer Skills & Project Tech Stack:** Both `Developer.skills` and `Project.techStack` reference shared `Skill` entities via `developer_skills` and `project_tech_stack`. Skill names are resolved case-insensitively and created automatically in `skills` when first referenced.
- **Project Membership:** `ProjectMember` models the many-to-many association between `Developer` and `Project` with a `ProjectMemberRole` (`ADMIN`, `MENTOR`, `MEMBER`) and `joined_at` timestamp. Querying projects by developer ID (`GET /api/v1/projects/developer/{developerId}`) returns projects where the developer is either the `projectOwner` or a `ProjectMember`.

---

## H. API Documentation

> **Scope Note:** Separate `DELETE`, `Skill`, and `ProjectMember` HTTP endpoints are **not** implemented because they are outside the Lab 01 assignment scope.

### Health & Status Endpoints

| Method | Route | Purpose | Expected Status |
| :--- | :--- | :--- | :--- |
| `GET` | `/health` | Basic liveness check returning plain text | `200 OK` |
| `GET` | `/api/v1/status` | Service metadata (`Service`, `Status`, `Version`, `Timestamp`) | `200 OK` |

### Developer Endpoints (`/api/v1/developers`)

| Method | Route | Purpose | Expected Statuses |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/developers` | Create a new developer profile | `201 Created`, `400 Bad Request`, `409 Conflict` |
| `GET` | `/api/v1/developers` | List all developers | `200 OK` |
| `GET` | `/api/v1/developers/{id}` | Fetch a single developer by ID | `200 OK`, `404 Not Found` |
| `PUT` | `/api/v1/developers/{id}` | Completely replace a developer profile | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/developers/{id}` | Partially update supplied developer fields | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/developers/search?skill={skill}` | Case-insensitive search by skill name | `200 OK` |

#### Developer Request & Response Fields

- **Request DTOs:**
  - `CreateDeveloperRequest` (`POST`) & `ReplaceDeveloperRequest` (`PUT`):
    - Required: `name` (2–100 chars), `email` (valid email, max 255), `phoneNumber` (7–25 chars), `bio` (max 1000), `yearsOfExperience` (0.0–60.0)
    - Optional: `city` (max 100), `skills` (`List<String>`), `githubUrl` (max 255), `linkedInUrl` (max 255)
  - `UpdateDeveloperRequest` (`PATCH`): all fields optional.
- **Response DTO (`DeveloperResponse`):**
  `id`, `name`, `email`, `phoneNumber`, `bio`, `city`, `skills`, `linkedInUrl`, `githubUrl`, `yearsOfExperience`, `createdAt`, `updatedAt`.

#### Developer JSON Examples

`POST /api/v1/developers` and `PUT /api/v1/developers/{id}` request body:
```json
{
  "name": "Aarav Sharma",
  "email": "aarav.sharma@example.com",
  "phoneNumber": "9876543210",
  "bio": "Backend engineer building Spring Boot microservices.",
  "city": "Bengaluru",
  "skills": ["Java", "Spring Boot"],
  "yearsOfExperience": 4.5,
  "githubUrl": "https://github.com/aarav-sharma",
  "linkedInUrl": "https://linkedin.com/in/aarav-sharma"
}
```

`PATCH /api/v1/developers/{id}` request body:
```json
{
  "city": "Chennai",
  "bio": null
}
```

`DeveloperResponse` (`201 Created` / `200 OK`):
```json
{
  "id": 1,
  "name": "Aarav Sharma",
  "email": "aarav.sharma@example.com",
  "phoneNumber": "9876543210",
  "bio": "Backend engineer building Spring Boot microservices.",
  "city": "Chennai",
  "skills": ["Java", "Spring Boot"],
  "linkedInUrl": "https://linkedin.com/in/aarav-sharma",
  "githubUrl": "https://github.com/aarav-sharma",
  "yearsOfExperience": 4.5,
  "createdAt": "2026-12-14T23:47:52.833595",
  "updatedAt": "2026-12-14T23:47:53.030521"
}
```

---

### Project Endpoints (`/api/v1/projects`)

| Method | Route | Purpose | Expected Statuses |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/projects` | Create a new project for an existing owner | `201 Created`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/projects` | List all projects | `200 OK` |
| `GET` | `/api/v1/projects/{projectId}` | Fetch a single project by ID | `200 OK`, `404 Not Found` |
| `PUT` | `/api/v1/projects/{projectId}` | Completely replace a project | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/projects/{projectId}` | Partially update supplied project fields | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/projects/search?skill={skill}` | Case-insensitive search by `techStack` skill name | `200 OK` |
| `GET` | `/api/v1/projects/developer/{developerId}` | List projects owned by or joined by a developer | `200 OK` |

#### Project Request & Response Fields

- **Request DTOs:**
  - `CreateProjectRequest` (`POST`) & `ReplaceProjectRequest` (`PUT`):
    - Required: `projectTitle` (2–255 chars), `projectDescription` (max 2000), `ownerId` (`Long`)
    - Optional: `techStack` (`List<String>`), `gitHubUrl` (max 255)
  - `UpdateProjectRequest` (`PATCH`): all fields optional.
- **Response DTO (`ProjectResponse`):**
  `projectId`, `projectTitle`, `projectDescription`, `ownerId`, `ownerName`, `techStack`, `members` (`developerId`, `developerName`, `role`, `joinedAt`), `gitHubUrl`, `projectCreatedAt`.

#### Project JSON Examples

`POST /api/v1/projects` and `PUT /api/v1/projects/{projectId}` request body:
```json
{
  "projectTitle": "DevConnect Hub",
  "projectDescription": "Collaborative developer networking platform built with Spring Boot.",
  "ownerId": 1,
  "techStack": ["Java", "Spring Boot", "PostgreSQL"],
  "gitHubUrl": "https://github.com/devconnect/hub"
}
```

`PATCH /api/v1/projects/{projectId}` request body:
```json
{
  "projectDescription": "Updated description while preserving title and techStack.",
  "projectTitle": null,
  "techStack": null
}
```

`ProjectResponse` (`201 Created` / `200 OK`):
```json
{
  "projectId": 1,
  "projectTitle": "DevConnect Hub",
  "projectDescription": "Updated description while preserving title and techStack.",
  "ownerId": 1,
  "ownerName": "Aarav Sharma",
  "techStack": ["Java", "Spring Boot", "PostgreSQL"],
  "members": [],
  "gitHubUrl": "https://github.com/devconnect/hub",
  "projectCreatedAt": "2026-12-14T23:47:54.102315"
}
```

### PUT vs. PATCH & Explicit-Null Behavior

- **`PUT` (Complete Replacement):** Validates all mandatory fields (`@NotBlank` / `@NotNull`) and overwrites every mutable field—including clearing optional fields (`city`, `githubUrl`, `linkedInUrl`, `gitHubUrl`, `skills`, `techStack`) if omitted or set to `null`. Server-controlled fields (`id`/`projectId`, `createdAt`/`projectCreatedAt`) and existing relationships (`ownedProjects`, `joinedProjects`, `members`) are preserved.
- **`PATCH` (Partial Update & Explicit-Null Handling):** Only non-null fields present in `UpdateDeveloperRequest` / `UpdateProjectRequest` are applied. Both **omitted fields** and **explicit `null` fields** (e.g., `"bio": null` or `"techStack": null`) deserialize to `null` and leave the existing database value unchanged. Passing an empty list (`"skills": []` or `"techStack": []`) clears that collection, while passing a blank string for a mandatory field (`name`, `email`, `phoneNumber`, `bio`, `projectTitle`, `projectDescription`) returns `400 Bad Request`.

---

## I. Error Handling

| HTTP Status | Trigger Conditions |
| :--- | :--- |
| `400 Bad Request` | Bean validation failures on `@Valid` DTOs, or blank strings supplied in `PATCH` for mandatory fields (`name`, `email`, `phoneNumber`, `bio`, `projectTitle`, `projectDescription`) |
| `404 Not Found` | `GET`, `PUT`, or `PATCH` targeting a non-existent developer `id` or `projectId`; `POST`, `PUT`, or `PATCH` on a project referencing a non-existent `ownerId` |
| `409 Conflict` | Creating or updating a developer with an `email` or `phoneNumber` already used by another developer; creating or updating a project with a `projectTitle` (case-insensitive) that already exists for the same `ownerId` |

Note: Collection endpoints (`GET /api/v1/developers`, `GET /api/v1/developers/search`, `GET /api/v1/projects`, `GET /api/v1/projects/search`, `GET /api/v1/projects/developer/{developerId}`) return `200 OK` with `[]` when no matching records exist.

---

## J. Testing and Verification Evidence

The following checks were executed and verified against the final codebase:

- **Maven Test Suite (`.\mvnw.cmd clean test`):**
  - **33 tests run, 0 failures, 0 errors, 0 skipped (`BUILD SUCCESS`)**:
    - `DevConnectApplicationTests` (1): full Spring context startup against PostgreSQL 16 (`devconnectc`).
    - `DeveloperControllerTest` (8) & `ProjectControllerTest` (7): `@WebMvcTest` controller, validation, status code, and DTO contract tests.
    - `DeveloperServiceImplTest` (9) & `ProjectServiceImplTest` (8): Mockito unit tests covering create, `PUT`, `PATCH` omitted/explicit-`null`/empty-collection handling, duplicate conflicts, skill searches, and project membership mapping.
- **PostgreSQL & Hibernate Schema Verification:**
  - Confirmed `devconnect_c` authentication and `public` schema privileges in PostgreSQL 16 (`devconnectc`).
  - Verified all 6 tables (`developers`, `projects`, `skills`, `developer_skills`, `project_tech_stack`, `project_members`), primary keys, foreign keys, unique constraints, and `project_members_role_check`.
- **Live API, Query & Restart Persistence Verification:**
  - Verified Spring Boot startup on port `8080`, all Developer and Project endpoints (`POST`, `GET`, `PUT`, `PATCH`), duplicate `409` conflicts, missing-resource `404` responses, case-insensitive skill searches, and `GET /api/v1/projects/developer/{developerId}` (for both project owner and a `MEMBER` row in `project_members`).
  - Stopped and restarted the Spring Boot application and verified created developers, projects, tech stacks, and `project_members` persisted in PostgreSQL across the restart.
- **Postman Collection Verification:**
  - Created `postman/DevConnect-Lab01.postman_collection.json` (21 requests across 3 folders) and `postman/DevConnect-Local.postman_environment.json`.
  - Validated JSON syntax and executed all 21 collection requests via PowerShell against the running application on `http://localhost:8080`, observing all expected HTTP statuses (`201`, `200`, `404`, `409`).
  - **Disclosure:** `newman` is not installed in this environment, so the Postman JavaScript `pm.test` assertion scripts inside the collection have **not yet been executed in Newman or Postman Collection Runner**.

---

## K. Postman Instructions

1. Start PostgreSQL 16 and launch the Spring Boot app (`.\mvnw.cmd spring-boot:run`).
2. Open Postman, click **Import**, and import both files:
   - [postman/DevConnect-Lab01.postman_collection.json](postman/DevConnect-Lab01.postman_collection.json)
   - [postman/DevConnect-Local.postman_environment.json](postman/DevConnect-Local.postman_environment.json)
3. Select **`DevConnect-Local`** in Postman's top-right environment dropdown.
4. Open **Collection Runner** on **`DevConnect Lab 01 API Collection`** and run the folders in order:
   1. `Developer API`
   2. `Project API`
   3. `Negative and conflict tests`

For detailed request tables, environment variable flow, and SQL cleanup instructions, see [postman/POSTMAN_TESTING_GUIDE.md](postman/POSTMAN_TESTING_GUIDE.md).

---

## L. Known Limitations

- **Postman JS assertions not run via Newman:** Because Newman is not installed locally, the `pm.test` JavaScript assertions inside `DevConnect-Lab01.postman_collection.json` must be run in the Postman desktop Collection Runner (or Newman) for final assertion execution.
- **No `DELETE`, `Skill`, or `ProjectMember` HTTP APIs:** Excluded intentionally to match Lab 01 assignment scope; `ProjectMember` persistence and membership queries were verified via SQL insertion plus `GET /api/v1/projects/{projectId}` and `GET /api/v1/projects/developer/{developerId}`.
- **No global `@RestControllerAdvice` handler:** Error responses rely on Spring Boot's default `ResponseStatusException` and validation error handling, which is sufficient for Lab 01 status code contracts.
- **Database dependency in `DevConnectApplicationTests`:** `DevConnectApplicationTests.contextLoads` connects to the configured PostgreSQL `devconnectc` instance, so PostgreSQL must be running when executing the full `.\mvnw.cmd clean test` suite.
