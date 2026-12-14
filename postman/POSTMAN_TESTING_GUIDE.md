# DevConnect Lab 01 — Postman Testing Guide

This guide explains how to import, configure, and run the DevConnect Group C Lab 01 Postman collection against the local Spring Boot backend and PostgreSQL database.

## 1. Deliverables

- `postman/DevConnect-Lab01.postman_collection.json` — Postman Collection v2.1 containing 21 requests across 3 folders (`Developer API`, `Project API`, and `Negative and conflict tests`).
- `postman/DevConnect-Local.postman_environment.json` — Local environment preconfigured with `baseUrl` (`http://localhost:8080`) and dynamic runtime variables.

## 2. Prerequisites

1. Ensure PostgreSQL 16 is running on `localhost:5432` with the `devconnectc` database and `devconnect_c` role configured per `src/main/resources/application.properties`.
2. Start the Spring Boot application from `D:\Projects\1. LAB\DevConnectGroupC`:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
3. Confirm the backend is listening:
   - `GET http://localhost:8080/health` returns `Devconnect backend is LIVE and HEALTHY!!!`
   - `GET http://localhost:8080/api/v1/status` returns JSON with `"Status": "Running"`.

## 3. Importing & Selecting the Environment in Postman

1. Open Postman and click **Import**.
2. Select both files from `postman/`:
   - `DevConnect-Lab01.postman_collection.json`
   - `DevConnect-Local.postman_environment.json`
3. In the top-right environment selector dropdown, select **`DevConnect-Local`** (do not leave it on *No Environment*).

## 4. Recommended Execution Order & Collection Runner

The collection is designed to run sequentially from top to bottom via **Postman Collection Runner**:

1. **Developer API** (7 requests)
2. **Project API** (7 requests)
3. **Negative and conflict tests** (7 requests)

To run all requests automatically:
1. Click the **`DevConnect Lab 01 API Collection`** folder in the sidebar and click **Run**.
2. Verify **`DevConnect-Local`** is selected in the top-right dropdown.
3. Keep the default folder/request order and click **Run DevConnect Lab 01 API Collection**.

### How IDs & Unique Values Are Automatically Populated

- **Unique test inputs:** Pre-request scripts on `Create Developer`, `Create Second Developer`, `Create Project`, and duplicate conflict requests generate timestamped email addresses (`dev1.<timestamp>@devconnect.test`, `dev2.<timestamp>@devconnect.test`), phone numbers, and project titles (`DevConnect Hub <timestamp>`). You can run the collection repeatedly without colliding with prior runs.
- **Captured environment variables:**
  - `Create Developer` saves `developerId` and `developerCreatedAt` (and uses `developerEmail` / `developerPhone`).
  - `Create Second Developer` saves `secondDeveloperId`.
  - `Create Project` uses `{{developerId}}` as `ownerId` and saves `projectId` and `projectCreatedAt`.
  - `Replace Project (PUT)` updates `projectTitle` (`... v2`) so the subsequent duplicate project conflict test reuses the exact stored title and owner.

## 5. Expected Status Codes

| Folder | Request | Method & Path | Expected Status |
| :--- | :--- | :--- | :---: |
| Developer API | Create Developer | `POST /api/v1/developers` | `201 Created` |
| Developer API | Create Second Developer | `POST /api/v1/developers` | `201 Created` |
| Developer API | Get All Developers | `GET /api/v1/developers` | `200 OK` |
| Developer API | Get Developer by ID | `GET /api/v1/developers/{{developerId}}` | `200 OK` |
| Developer API | Replace Developer (PUT) | `PUT /api/v1/developers/{{developerId}}` | `200 OK` |
| Developer API | Partially Update Developer (PATCH) | `PATCH /api/v1/developers/{{developerId}}` | `200 OK` |
| Developer API | Search Developers by Skill | `GET /api/v1/developers/search?skill=java` | `200 OK` |
| Project API | Create Project | `POST /api/v1/projects` | `201 Created` |
| Project API | Get All Projects | `GET /api/v1/projects` | `200 OK` |
| Project API | Get Project by ID | `GET /api/v1/projects/{{projectId}}` | `200 OK` |
| Project API | Replace Project (PUT) | `PUT /api/v1/projects/{{projectId}}` | `200 OK` |
| Project API | Partially Update Project (PATCH) | `PATCH /api/v1/projects/{{projectId}}` | `200 OK` |
| Project API | Search Projects by Skill | `GET /api/v1/projects/search?skill=docker` | `200 OK` |
| Project API | Get Projects by Developer ID | `GET /api/v1/projects/developer/{{developerId}}` | `200 OK` |
| Negative and conflict tests | Get Missing Developer ID (404) | `GET /api/v1/developers/999999` | `404 Not Found` |
| Negative and conflict tests | Create Developer Duplicate Email (409) | `POST /api/v1/developers` | `409 Conflict` |
| Negative and conflict tests | Create Developer Duplicate Phone Number (409) | `POST /api/v1/developers` | `409 Conflict` |
| Negative and conflict tests | Search Developers by Skill - No Matches | `GET /api/v1/developers/search?skill=NonExistentSkillXYZ` | `200 OK` (`[]`) |
| Negative and conflict tests | Get Missing Project ID (404) | `GET /api/v1/projects/999999` | `404 Not Found` |
| Negative and conflict tests | Create Project Missing Owner ID (404) | `POST /api/v1/projects` | `404 Not Found` |
| Negative and conflict tests | Create Project Duplicate Title for Same Owner (409) | `POST /api/v1/projects` | `409 Conflict` |

## 6. Interpreting Test Results

- Each request includes automated **Tests** verifying status codes, response DTO shapes (ensuring JPA entity internals are not exposed), server-controlled IDs and timestamps across `PUT`/`PATCH`, explicit `null` and omitted-field preservation in `PATCH`, case-insensitive skill search filtering, and `404`/`409` error behavior.
- In Postman Collection Runner, all requests should report **0 Failed** assertions.
- If `Create Developer` fails with connection refused, verify Spring Boot is running on `localhost:8080`.
- If `Get Developer by ID` or `Create Project` fails due to missing `{{developerId}}`, make sure **`DevConnect-Local`** is selected and run from `Create Developer` onward.

## 7. Cleaning Up Test Records Safely

Because Lab 01 does not expose `DELETE` APIs, Postman runs persist test records in PostgreSQL. To remove only records created by the Postman collection without affecting other data, connect to `devconnectc` in `psql` and run:

```sql
DELETE FROM project_members
WHERE project_id IN (SELECT project_id FROM projects WHERE project_title LIKE 'DevConnect Hub %');

DELETE FROM project_tech_stack
WHERE project_id IN (SELECT project_id FROM projects WHERE project_title LIKE 'DevConnect Hub %');

DELETE FROM projects
WHERE project_title LIKE 'DevConnect Hub %';

DELETE FROM developer_skills
WHERE developer_id IN (SELECT id FROM developers WHERE email LIKE '%@devconnect.test');

DELETE FROM developers
WHERE email LIKE '%@devconnect.test';
```
