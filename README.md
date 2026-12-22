# Candidate Portal

A Java Spring Boot API and React interface for managing candidate profiles. The application supports account registration and login, JWT-protected candidate operations, candidate search/filtering, and PostgreSQL persistence.

## Features

- Register an account and log in with a username and password.
- Store account passwords as BCrypt hashes and issue short-lived JWT access tokens.
- Create, view, partially update, and delete candidates.
- Search by name, email, title, or location; filter by location, current title, exact skill, and experience range.
- Paginate candidate search results and sort by newest, last name, or recently updated.
- Validate request data and return errors for invalid input, duplicate emails/usernames, and missing candidates.
- Use a React/Vite frontend for authentication and candidate management.

## Technology

- Java 21, Spring Boot 4, Spring MVC, Spring Data JPA, Hibernate, Jakarta Validation, Spring Security
- PostgreSQL, Docker Compose, Lombok, Flyway
- React, Vite, and `lucide-react`

## Project structure

```text
src/main/java/com/recruitment/candidateportal/
  auth/          registration, login, JWT security, password hashing
  candidate/     candidate REST API, DTOs, mapping, search, persistence
  exception/     API exception handling
  user/          account entity and repository
src/main/resources/  application configuration and SQL migration files
src/test/java/       backend integration and security tests
frontend/            React/Vite client
docs/                technical design and AI usage notes
```

## Prerequisites

- JDK 21
- Docker Desktop installed and running, with Docker Compose available, for the local PostgreSQL service
- Node.js `^20.19.0` or `>=22.12.0` and npm for the frontend

## Run locally

### 1. Configure local secrets

From the repository root, copy `.env.example` to `.env` and fill in local values. Spring Boot imports this root `.env` from the project working directory; Docker Compose also reads it for its PostgreSQL variables. In IntelliJ, set the run configuration's working directory to the repository root. The root `.env` is ignored by Git.

`DB_URL` should point to `jdbc:postgresql://localhost:5432/candidate_portal`. `DB_USERNAME` and `DB_PASSWORD` must match the Compose database credentials. `JWT_SECRET` must be a base64url-encoded random secret that decodes to at least 32 bytes. Generate one in PowerShell with:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()
[Convert]::ToBase64String($bytes).TrimEnd('=').Replace('+', '-').Replace('/', '_')
```

Do not commit `.env` or place real credentials in `application.properties`.

### 2. Start the backend and database

Make sure Docker Desktop is running before starting PostgreSQL or the backend. The backend uses the PostgreSQL service defined in `compose.yaml`.

From the repository root:

```powershell
docker compose up -d postgres
.\mvnw.cmd spring-boot:run
```

On macOS/Linux, run `docker compose up -d postgres` and `./mvnw spring-boot:run` from the repository root.

The backend listens on `http://localhost:8081`; PostgreSQL is published on port `5432`. Spring Boot's Docker Compose integration can start the Compose service when the application starts, provided Docker Desktop is running.

### 3. Start the React frontend

In another terminal:

```powershell
cd frontend
Copy-Item .env.example .env
npm install
npm run dev
```

On macOS/Linux, use `cp .env.example .env` in `frontend/`, then run `npm install` and `npm run dev`.

Open `http://localhost:5173`. `frontend/.env` can override the API URL with `VITE_API_BASE_URL`; by default the UI uses `http://localhost:8081`. The backend's development CORS setting allows `http://localhost:5173`.

The UI provides registration/login, a candidate directory with search, filters, pagination, create/edit/delete actions, and a read-only candidate details view. The access token is held in browser `sessionStorage` for the current session.

## API overview

Authentication endpoints are public. All other application endpoints require `Authorization: Bearer <accessToken>`.

| Method | Endpoint | Description |
| --- | --- | --- |
| `POST` | `/api/auth/register` | Create an account and receive an access token |
| `POST` | `/api/auth/login` | Authenticate and receive an access token |
| `POST` | `/api/candidates` | Create a candidate |
| `GET` | `/api/candidates/{id}` | View a candidate |
| `GET` | `/api/candidates` | Search/filter candidates; paginated |
| `PATCH` | `/api/candidates/{id}` | Update supplied candidate fields |
| `DELETE` | `/api/candidates/{id}` | Delete a candidate |

Candidate search accepts optional query parameters: `query`, `location`, `currentTitle`, `skill`, `minExperience`, `maxExperience`, `page`, `size`, and `sort`. `query` looks across first name, last name, email, title, and location. Skill matching is case-insensitive exact matching. Page numbering starts at zero, page size is limited to 100, and `sort` accepts `newest` (default), `name`, or `updated`.

Candidate fields are first name, last name, email, phone, location, current title, years of experience, skills, and summary. Names, title, and location are limited to 30 characters; email to 254; phone to exactly 10 digits; skills to 50 entries of up to 100 characters each; summary to 400 words. Candidate IDs are `Long` values. Creation/update timestamps are generated by the entity lifecycle callbacks.

Springdoc/OpenAPI dependencies are included for API documentation.

## Database

The application connects to PostgreSQL using the connection values in the root `.env` file. Flyway manages database schema creation and versioning through SQL migration files located in `src/main/resources/db/migration`. Hibernate uses `ddl-auto=validate` to verify that the database schema matches the JPA entities without modifying it. Candidate records, their skills, and user accounts are stored in PostgreSQL.

## Build and tests

Compile the backend:

```powershell
.\mvnw.cmd -DskipTests compile
```

Run the current automated test suite:

```powershell
.\mvnw.cmd test
```

The backend suite uses Testcontainers PostgreSQL, so Docker Desktop must be running. It covers authentication, candidate API operations, search/filtering, validation, and security utilities.

Run the frontend tests:

```powershell
cd frontend
npm test
```

The frontend suite uses Vitest, React Testing Library, and jsdom to cover registration, login failures, combined filters and sorting, candidate creation, and API errors.

Build the frontend:

```powershell
cd frontend
npm run build
```

## Assignment documents

- [Technical design and growth plan](docs/technical-design.md)
- [AI-assisted development process](docs/ai-usage.md)
- [Project walkthrough](docs/PROJECT_WALKTHROUGH.md) ([PDF version](docs/Candidate-Portal-Project-Walkthrough.pdf))
- [Visual UI screenshots PDF](docs/Candidate-Portal-UI-Screenshots.pdf)

## Local configuration files

The root `.env` and `frontend/.env` contain machine-specific values and are ignored by Git. The repository includes `.env.example` and `frontend/.env.example` as templates. Keep real credentials and JWT secrets in local environment files, and do not commit them.

To verify that the local files are ignored:

```powershell
git check-ignore -v .env frontend/.env
git status --short
git diff --cached
```
