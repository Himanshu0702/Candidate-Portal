# Candidate Portal

Spring Boot application for managing candidate information. It uses PostgreSQL for persistence.

## Configure the database

Database connection details are supplied through environment variables. Do not put real credentials in `application.properties`, commit them to Git, or add them to this README.

Set these variables in the shell or IDE run configuration before starting the application:

| Variable | Example format |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/candidate_portal` |
| `DB_USERNAME` | your local PostgreSQL username |
| `DB_PASSWORD` | your local PostgreSQL password |

The same `DB_USERNAME` and `DB_PASSWORD` values are used by `compose.yaml` when starting its PostgreSQL service. The database name is `candidate_portal`.

### PowerShell

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/candidate_portal"
$env:DB_USERNAME = "your-local-db-user"
$env:DB_PASSWORD = "your-local-db-password"
docker compose up -d postgres
$dbPort = (docker compose port postgres 5432).Split(':')[-1]
$env:DB_URL = "jdbc:postgresql://localhost:$dbPort/candidate_portal"
.\mvnw.cmd spring-boot:run
```

### Bash

```bash
export DB_URL='jdbc:postgresql://localhost:5432/candidate_portal'
export DB_USERNAME='your-local-db-user'
export DB_PASSWORD='your-local-db-password'
docker compose up -d postgres
db_port=$(docker compose port postgres 5432 | awk -F: '{print $NF}')
export DB_URL="jdbc:postgresql://localhost:${db_port}/candidate_portal"
./mvnw spring-boot:run
```

In IntelliJ IDEA, add `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` to the run configuration's environment variables. Keep real values in your local IDE configuration only.

## Check that secrets are not staged

Confirm the properties file contains environment variable placeholders, then check that local secret files are ignored:

```powershell
git check-ignore -v .env src/main/resources/application-local.properties
git diff -- src/main/resources/application.properties .gitignore README.md
```

`application.properties` remains part of the project and contains no database credentials. Before pushing, inspect the staged changes with `git diff --cached` and search the repository and commit history for any credentials that may have been committed previously. If a credential was committed before, rotate it; removing it from the latest file does not remove it from Git history.
