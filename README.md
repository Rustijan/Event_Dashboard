# EventHub Final Project — Student Starter

Build a Java 25 Spring Boot MVC application for event organizers and participants. Read the complete specification in [Task_EN.md](Task_EN.md) or [Task_RU.md](Task_RU.md) before you begin.

The starter contains the Maven configuration, Spring Boot entry point, Thymeleaf templates and CSS, ready-to-use PostgreSQL scripts, and an open acceptance-test suite. You implement the Java model, DTOs, interfaces and implementations, JDBC repositories, services, controllers, access filter, exception handling, and your own service unit tests. Keep the supplied templates, SQL scripts, and acceptance tests unchanged.

The starter initially contains only the application entry point under `src/main/java`. Therefore, the supplied tests will not compile until you create the required contracts and classes described in the specification. This is expected: the tests are an executable description of the target behavior.

## Requirements

- JDK 25;
- PostgreSQL;
- Internet access for the first Maven Wrapper run.

Check the selected JDK:

```bash
java -version
./mvnw -version
```

On Windows, use `mvnw.cmd` instead of `./mvnw`.

## Database setup

Create the database and its user once, as a PostgreSQL administrator:

```bash
psql -U postgres -f database/create-database.sql
```

That is the only manual step. The schema and demo data are managed by
[Flyway](https://documentation.red-gate.com/flyway): when the application starts it applies any
migration from `src/main/resources/db` that the database has not seen yet, and records it in the
`flyway_schema_history` table.

| Folder | Contents |
| --- | --- |
| `db/migration` | Schema and reference data. Always applied. |
| `db/demo` | Demo users, events and sessions. Leave out with `FLYWAY_LOCATIONS=classpath:db/migration`. |

To change the database, add a new file such as `db/migration/V4__add_waitlist.sql`. Never edit a
migration that has already been applied: Flyway checks their checksums and will refuse to start.

A database created earlier with the old `schema.sql`/`data.sql` scripts is detected and marked as
version 3 (`spring.flyway.baseline-version`), so its data is kept.

To start over with a clean demo database:

```sql
-- connected to the eventhub database as eventhub_user
DROP SCHEMA public CASCADE;
CREATE SCHEMA public;
```

then start the application again. Demo session dates are relative to the moment the demo
migration runs, so they start in the future.

Connection settings (defaults shown):

```text
DB_URL=jdbc:postgresql://localhost:5432/eventhub
DB_USERNAME=eventhub_user
DB_PASSWORD=eventhub_password
```

The demonstration accounts use password `Password123!`:

| Role | Email |
| --- | --- |
| Organizer | `organizer@eventhub.local` |
| Participant | `participant@eventhub.local` |

## Run with Docker (quickest)

Needs only [Docker Desktop](https://www.docker.com/products/docker-desktop/); no JDK or PostgreSQL install.

```bash
docker compose up --build
```

Open [http://localhost:8080/events](http://localhost:8080/events) and sign in with a demo account above.
Compose starts PostgreSQL 18 first, waits until it is healthy, then starts the app; Flyway
creates the tables and demo data on the first start.

| Command | What it does |
| --- | --- |
| `docker compose up --build -d` | Start in the background |
| `docker compose logs -f app` | Follow the application log |
| `docker compose down` | Stop (data is kept in the `eventhub-db` volume) |
| `docker compose down -v` | Stop and delete the data, for a fresh demo next time |

Inside Docker the database is reachable from your machine on port **5433** (so it does not clash
with a local PostgreSQL on 5432). Ports and credentials can be changed with the variables
`APP_PORT`, `DB_PORT`, `DB_USERNAME`, `DB_PASSWORD`, or in a `.env` file.

The image is built in two stages (JDK to build, JRE to run), runs as a non-root user, and
splits the jar into layers so a code change only rebuilds the small application layer.

## Build and run without Docker

Requires JDK 25 and a local PostgreSQL set up as in [Database setup](#database-setup).

```bash
./mvnw test
./mvnw spring-boot:run
```

On Windows, use `.\mvnw.cmd` instead of `./mvnw`.

The test suite uses an H2 in-memory database and does not require PostgreSQL or Docker.

Open [http://localhost:8080/events](http://localhost:8080/events).

Do not commit real deployment passwords. The supplied passwords are only for local development.
