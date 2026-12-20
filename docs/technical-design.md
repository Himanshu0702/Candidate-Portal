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

I validate required names, email and phone formats, text lengths, nonnegative experience, skill limits, and summary word count at the API boundary. My services check email/username uniqueness and candidate existence. I use the global exception handler for candidate-not-found, duplicate-email, and bean-validation errors. I use Spring's `ResponseStatusException` handling for authentication errors.

## How I would scale this design

My current modular monolith is enough for the assignment. If record counts and usage grow, I would:

1. Run multiple stateless API instances behind a load balancer. I would keep signing secrets in a managed secret store and plan key rotation.
2. Add request and database metrics, structured logs, tracing, health checks, rate limits, and alerting. I would disable SQL statement logging in production.
3. Move schema management to migrations, set connection-pool limits, add backups, and review query plans. I would index fields used by common filters/sorts, such as normalized name, location, title, experience, and skill. If substring search became slow, I would evaluate PostgreSQL full-text/trigram search or a dedicated search index.
4. Add caching only for read patterns that benefit and for which I can define safe invalidation. I would consider read replicas if database metrics showed the need.
5. Keep the modules in one deployable application until independent scaling or team ownership gave me a concrete reason to split services. If I split them, I would first define reliable API/event boundaries and service ownership.
6. Add candidate ownership or tenant boundaries and role/permission checks if the product became multi-tenant or needed recruiter/admin distinctions. Today, I intentionally give every authenticated account the same access.
7. Add a durable background-processing mechanism only if future work such as bulk imports, report generation, or notifications becomes too slow for an HTTP request. I would avoid a queue until measured requirements justify operating one.

My search endpoint already paginates and combines its optional filters in the database. As records grow, I would review actual query plans before adding indexes, paying particular attention to skill lookups and text substring searches. I would tune the Hikari connection pool against database capacity, then consider caching only for measured, frequently repeated reads with clear invalidation rules. Stateless JWT validation makes multiple application instances possible; I would put them behind a load balancer and centralize metrics and logs so requests can be traced across instances.

## Logging

I currently rely on Spring Boot's default application logging and have `spring.jpa.show-sql=true` for local development. That prints SQL but is noisy and is not an application-level audit trail. Before production, I would disable SQL logging, add structured operational logs and metrics, and avoid recording credentials, JWTs, or candidate personal data.

## Testing

I have 9 backend tests: 6 Testcontainers-backed API integration tests for context startup, registration/login, candidate CRUD and access control, combined search filters, invalid/malformed requests, and duplicate email; and 3 security utility tests for BCrypt and JWT validation. I ran `mvnw test` successfully on 2026-12-20. My frontend suite uses Vitest, React Testing Library, and jsdom to cover registration, failed login, combined filter/sort requests, candidate creation, and API errors. I have not added dedicated CandidateService unit tests or exhaustive tests for every validation and database failure scenario.

## Known limitations and remaining work

- My candidate skills mapping is lazy, while list results are mapped to response DTOs. I should watch query counts for N+1 behavior and consider a fetch strategy/projection if usage grows.
- My current database schema strategy is Hibernate `update`; Flyway SQL is present but disabled, so fresh-install and upgrade behavior is not driven by versioned migrations.
- My Compose service pins PostgreSQL to major version 18 and stores data in the named `candidate_portal_data` volume mounted at `/var/lib/postgresql`. A Compose recreation preserves this volume. Existing local database data must be copied into the named volume before switching this configuration; I must not remove the prior anonymous volume until that copy and application check are confirmed.
- My frontend tests cover key UI/API paths but do not replace browser-level checks of every interaction.
- I have not added per-user candidate ownership or tenant isolation.
- I have not added deployment configuration, TLS termination, rate limiting, refresh-token lifecycle, or an audit trail.
