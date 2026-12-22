# My Technical Design and Growth Plan

## Scope

I built Candidate Portal as a small application for managing candidate profiles. I included account registration and login, candidate management through a REST API, and a React interface for recruiters.

## Architecture

I chose a modular monolith because the assignment is small enough to run as one application, while still benefiting from clear feature boundaries.

```text
React/Vite browser client
        | JSON + Bearer JWT
        v
Spring MVC controllers and request validation
        |
        v
Candidate/Auth services and security utilities
        |
        v
Spring Data repositories and Hibernate
        |
        v
PostgreSQL
```

I grouped the Java code by feature under `com.recruitment.candidateportal`. I use `candidate` for candidate controllers, DTOs, mapping, model, repository, validation, and service code. I use `auth` for authentication endpoints, DTOs, service, JWT/security configuration, and password hashing. I keep the account entity and repository in `user`, and candidate error handling in `exception`.

## Data model

### Candidate

I model a candidate with a generated `Long` ID, first and last name, unique email, ten-digit phone number, optional location and current title, optional years of experience, skills, an optional professional summary, and creation/update timestamps. I store skills in the `candidate_skills` collection table. I validate the request DTOs and entity fields so invalid candidate data is rejected at the API boundary.

I set the field limits to 30 characters for names, location, and title; 254 for email; exactly 10 digits for phone; up to 50 skills with a maximum of 100 characters each; and a maximum of 400 words for the summary.

### User account

I reuse the existing `User` entity and `UserRepository` for authentication rather than adding a second account model. I store passwords as BCrypt hashes, exclude the hash from generated `toString()` output, and never include it in authentication responses. I have not added application roles.

## API behavior

- I expose `POST /api/auth/register` to validate and create an account, then return a bearer token.
- I expose `POST /api/auth/login` to verify the stored password hash and return a bearer token.
- I expose candidate endpoints to create, view by ID, partially update with `PATCH`, delete, and search/filter candidates.
- I combine supplied search criteria with a JPA `Specification`. My broad `query` search checks first name, last name, email, title, and location without case sensitivity. I use substring matching for location/title filters, numeric bounds for experience, and case-insensitive exact matching for skills.
- I return paginated search results. I set the API default to page zero with 20 results and limit page size to 100. My React client asks for 10 results per page.
- I support three allowlisted orderings through the `sort` query parameter: `newest` (creation time descending), `name` (last name then first name ascending), and `updated` (update time descending). Each ordering has an ID tie-breaker so rows with equal timestamps/names stay in a stable order. The UI sends the selected ordering together with filters and pagination.
- I use Jakarta Validation for request data. My API returns 404 for a missing candidate, 409 for duplicate candidate email or username, and 400 for invalid request fields. Invalid login returns 401.

## Authentication and security

I configured Spring Security to use stateless sessions. I made registration and login public and require a valid bearer token for my other application routes. I sign and validate JWTs with HS256, and include an issuer, subject, issue time, and expiration time in each token. I read the base64url signing secret from `JWT_SECRET`; it must decode to at least 32 bytes. I set token lifetime to 15 minutes and use Spring Security's BCrypt `PasswordEncoder` for password hashing.

My frontend sends the token in the `Authorization` header and stores it in browser `sessionStorage` for the current session. I allow the local Vite origin `http://localhost:5173` through CORS. I have not implemented roles, token revocation, refresh tokens, candidate ownership, rate limiting, or account recovery.

## Persistence and schema management

I use PostgreSQL through Docker Compose with database name `candidate_portal` and host port `5432`. I load database and JWT secrets from a root `.env` file, which Spring Boot imports and Docker Compose reads for variable substitution. I ignore that file in Git and provide `.env.example` with placeholders.

For the current local setup, I have `spring.jpa.hibernate.ddl-auto=update` and `spring.flyway.enabled=false`. I have Flyway dependencies and candidate SQL migration files in the project, but I am not applying those migrations at runtime. This helped me iterate locally, but it makes schema state less reproducible. Before production use, I would enable reviewed, versioned Flyway migrations and change Hibernate to validate the schema rather than update it automatically.

## Errors and validation

I use Jakarta Bean Validation to validate incoming request data, including required fields, email and phone formats, text lengths, nonnegative experience, and summary word count. My services handle business-level checks such as duplicate email/username detection and candidate existence.

I centralize exception handling using `@ControllerAdvice` in `GlobalExceptionHandler`. It handles custom application exceptions and common Spring MVC validation and request errors, returning appropriate HTTP status codes and structured error responses. For example, duplicate email or username returns 409 Conflict, a missing candidate returns 404 Not Found, invalid credentials return 401 Unauthorized, and invalid request data returns 400 Bad Request. Unexpected exceptions are logged and return a generic 500 Internal Server Error response.

## Logging

I currently rely on Spring Boot's default application logging and have `spring.jpa.show-sql=true` for local development. That prints SQL but is noisy and is not an application-level audit trail. Before production, I would disable SQL logging, add structured operational logs and metrics, and avoid recording credentials, JWTs, or candidate personal data.

## Testing

I have 10 backend tests: 7 integration tests using Spring MockMvc and Testcontainers PostgreSQL, covering application startup, authentication, candidate CRUD, access control, search filters, sorting, validation, and duplicate email handling; and 3 unit tests covering password hashing and JWT validation.

I also have 5 frontend tests using Vitest, React Testing Library, and jsdom, covering registration, login failure, combined search filters and sorting, candidate creation, and API error handling. I ran the backend and frontend test suites successfully.
