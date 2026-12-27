# Builds the frontend and the backend inside Docker, so the host needs neither Node nor Maven.
FROM node:24-slim AS frontend
WORKDIR /frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/public public
COPY frontend/src src
RUN npm run build

FROM maven:3-eclipse-temurin-17 AS backend
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
# Spring Boot serves these files from the same port as the API.
COPY --from=frontend /frontend/build src/main/resources/static
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=backend /build/target/vision-tagger-0.0.1-SNAPSHOT.jar app.jar
COPY docker-entrypoint.sh .
ENTRYPOINT ["sh", "/app/docker-entrypoint.sh"]
