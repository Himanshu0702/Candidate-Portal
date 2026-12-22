# My AI-Assisted Development Process

I used AI as a development assistant while building this assignment. I reviewed the suggestions, made the product and engineering decisions, and remain responsible for understanding the code I submit.

## Where I used AI

- I used AI to discuss the candidate model, field limits, DTO separation, and package boundaries.
- I used it to implement and refine PostgreSQL, local environment-variable, Hibernate/Flyway, and Docker Compose configuration.
- I used it to investigate startup errors involving PostgreSQL timezone settings, missing schema objects, and the user-table password-column mismatch.
- I used it to implement registration/login DTOs and endpoints, BCrypt password hashing, JWT creation/validation, stateless security configuration, and protected candidate routes.
- I used it to complete candidate CRUD routes and dynamic search/filtering with pagination.
- I used it to create the React/Vite interface, connect it to the API, and prepare the setup and design documentation.
- I used it to review the project against the assignment, add backend integration/security tests, and check the frontend production build.
- I used it to prepare the source-based interview guide and the user walkthrough; the walkthrough login/registration screenshots were captured from the running local frontend.

## How I checked the output

- I ran the application with PostgreSQL in Docker Compose and manually confirmed registration and login.
- During the assignment audit, I ran `mvnw test`: all 10 backend tests passed, including 7 integration tests using Testcontainers PostgreSQL and 3 security unit tests. I also ran `npm test` in the frontend directory, and all 5 frontend tests passed. The frontend production build with `npm run build` also completed successfully.
- The first audit test run exposed a PostgreSQL/JVM timezone mismatch and an invalid setup for the expired-token test. After correcting the test JVM timezone and test, another run showed unauthenticated candidate requests returning 403. I changed the API entry point to return 401 and reran the suite successfully.
- When errors occurred, I examined the application logs and database behavior, then used those observations to guide corrections instead of assuming the generated code was correct.
- I have not treated compilation or startup as proof that every behavior works. Backend integration tests exercise key API/authentication/search/error paths; I also built the frontend for production.

## Changes I made to AI-generated suggestions

- I asked for a feature-based package layout with separate controller, service, repository, model, DTO, security, and utility responsibilities, and I kept that structure.
- I set candidate-specific limits: names, location, and title up to 30 characters; phone exactly 10 digits; and summary up to 400 words. I applied those rules in request validation.
- I kept email length at 254 characters because valid email addresses can exceed 30 characters. I did not apply the name-length limit to email.
- I chose to reuse the existing `User` entity and `UserRepository` and not add roles, as required by my scope for this assignment.
- I kept real database and JWT credentials out of tracked configuration. I use the ignored root `.env` file locally and commit only a placeholder example.
- I reviewed the entity mapping against the PostgreSQL error when account registration failed because of a password-column mismatch. I used the actual schema/error information to guide the correction.

## Where I applied my own judgement

Most AI assistance in this project was scaffolding, debugging help, and discussion. The available project notes do not establish a major AI recommendation that I rejected outright, so I do not claim one. The decisions below show where I set or refined the direction and why:

- **I kept candidate update as a partial `PATCH`.** I wanted a recruiter to be able to change only selected fields rather than re-enter every creation field. `UpdateCandidateRequest` therefore allows omitted fields, and `CandidateService.updateCandidate` applies only non-null values. The trade-off is that null currently means “leave unchanged”, so an optional numeric field such as experience cannot be cleared with this request shape.
- **I chose different limits for names and email.** I set names, title, and location to 30 characters, phone to exactly 10 digits, and summary to a maximum of 400 words. I kept email at 254 characters instead of applying the name limit because email addresses can be longer. These choices are encoded in the candidate DTOs and model.
- **I kept the application as one Spring Boot service and one small React client.** The current assignment has one main workflow and does not need separate services, a frontend state library, or URL routing. React state and conditional rendering are enough for the login/workspace flow. The assignment also explicitly calls for one user type with no roles, which is why `SecurityConfig` does not add role-based authorization.
- **I chose Flyway for schema management.** I enabled Flyway and use versioned SQL migration files to manage database schema changes. Hibernate uses `ddl-auto=validate` to check the schema against the JPA entities rather than automatically modifying database tables. This makes database changes more controlled and reproducible.
- **I made local configuration explicit.** IntelliJ does not automatically load a root `.env` into every run configuration, so I added Spring Boot's optional `.env` import and documented that the working directory should be the project root. I kept secret values in ignored local files and placeholder values in example files.
- **I corrected behavior when tests and runtime evidence disagreed with assumptions.** PostgreSQL logs exposed the timezone mismatch; the authentication integration test exposed a 403 where the API should return 401. I used those failures to adjust configuration/security and reran the backend suite.

These are engineering choices and refinements, not all examples of rejecting a specific AI statement. If I remember a particular recommendation from my own development session that I decided against, I will add it here in my own words rather than infer it from the final code.

## How AI helped me

AI helped me move faster on scaffolding, repetitive DTO/controller work, error-log analysis, and documentation. I still had to review the generated output, make decisions that fit the assignment, and validate the application. I can explain the main data flow, validation, persistence, search, and authentication decisions in the submitted code, and I used tests and startup behavior to check important generated changes.
