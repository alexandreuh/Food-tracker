## Multi-stage Docker build that works with `docker compose up --build`
## without requiring Maven to be installed on the host.

FROM maven:3-eclipse-temurin-21 AS build

WORKDIR /project

# Cache dependencies first
COPY pom.xml ./
RUN mvn -q -DskipTests dependency:go-offline

# Build application
COPY src ./src
RUN mvn -q -DskipTests package


FROM eclipse-temurin:21-jre

WORKDIR /work
RUN mkdir -p /work/data

COPY --from=build /project/target/quarkus-app/ /work/quarkus-app/

EXPOSE 8080

# Quarkus must listen on all interfaces inside the container
ENV QUARKUS_HTTP_HOST=0.0.0.0

CMD ["java", "-jar", "/work/quarkus-app/quarkus-run.jar"]
