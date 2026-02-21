# food-tracker

Backend portfolio project implemented with **Quarkus + RESTEasy (JAX-RS)** and a **Hexagonal Architecture**.

## Tech stack

- Java 21
- Quarkus 3 (RESTEasy Classic, Jackson)
- JPA/Hibernate ORM + H2 (mem in dev/test, file in prod/docker)
- Quarkus Cache (Caffeine)
- Tests: JUnit 5, REST Assured, QuarkusTest

## Requirements coverage (quick)

- REST API with filtering + pagination (incl. prev/next links)
- Hypermedia navigation via **Link headers** (professor schema)
- Caching strategy: caches for daily report + food lookups (with invalidation)
- Tests:
  - Unit tests for domain/application logic
  - Persistence tests for JPA adapters
  - Integration tests for REST API verifying hypermedia paths

## Run with Docker

Build and start (persisted H2 file DB via volume):

```bash
docker compose up --build
```

API root:

- http://localhost:8080/demo/api

Stop:

```bash
docker compose down
```

## Run tests

If you have Maven installed:

```bash
mvn test
```

If you don't have Maven installed, you can run tests in a container:

```bash
docker run --rm -v "${PWD}:/project" -w /project maven:3.9-eclipse-temurin-21 mvn test
```

If you want to learn more about Quarkus, please visit its website: <https://quarkus.io/>.

## Running the application in dev mode

You can run your application in dev mode that enables live coding using:

```bash
mvn quarkus:dev
```

> **_NOTE:_**  Quarkus now ships with a Dev UI, which is available in dev mode only at <http://localhost:8080/q/dev/>.

## Packaging and running the application

The application can be packaged using:

```bash
mvn package
```

It produces the `quarkus-run.jar` file in the `target/quarkus-app/` directory.
Be aware that it’s not an _über-jar_ as the dependencies are copied into the `target/quarkus-app/lib/` directory.

The application is now runnable using `java -jar target/quarkus-app/quarkus-run.jar`.

If you want to build an _über-jar_, execute the following command:

```bash
mvn package -Dquarkus.package.jar.type=uber-jar
```

The application, packaged as an _über-jar_, is now runnable using `java -jar target/*-runner.jar`.

## Creating a native executable

You can create a native executable using:

```bash
mvn package -Dnative
```

Or, if you don't have GraalVM installed, you can run the native executable build in a container using:

```bash
mvn package -Dnative -Dquarkus.native.container-build=true
```

You can then execute your native executable with: `./target/food-tracker-1.0.0-SNAPSHOT-runner`

If you want to learn more about building native executables, please consult <https://quarkus.io/guides/maven-tooling>.

## Related Guides

- Hibernate ORM ([guide](https://quarkus.io/guides/hibernate-orm)): Define your persistent model with Hibernate ORM and Jakarta Persistence
- JDBC Driver - H2 ([guide](https://quarkus.io/guides/datasource)): Connect to the H2 database via JDBC
- Hibernate ORM with Panache ([guide](https://quarkus.io/guides/hibernate-orm-panache)): Simplify your persistence code for Hibernate ORM via the active record or the repository pattern
- RESTEasy Classic ([guide](https://quarkus.io/guides/resteasy)): REST endpoint framework implementing Jakarta REST and more
- Cache ([guide](https://quarkus.io/guides/cache)): Enable application data caching in CDI beans

## Provided Code

### Hibernate ORM

Create your first JPA entity

[Related guide section...](https://quarkus.io/guides/hibernate-orm)

[Related Hibernate with Panache section...](https://quarkus.io/guides/hibernate-orm-panache)


### RESTEasy JAX-RS

Easily start your RESTful Web Services

[Related guide section...](https://quarkus.io/guides/getting-started#the-jax-rs-resources)
