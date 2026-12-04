# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# Tests run in continuous integration (./mvnw verify); the image build only packages.
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre-jammy
RUN apt-get update \
    && apt-get install -y --no-install-recommends fontconfig fonts-dejavu-core \
    && rm -rf /var/lib/apt/lists/*
RUN useradd --system --uid 10001 --home-dir /app app && mkdir -p /app/data && chown -R app /app/data
WORKDIR /app
COPY --from=build /src/target/app.jar app.jar
ENV DATA_DIR=/app/data PORT=8080
USER 10001
EXPOSE 8080
CMD ["java", "-XX:MaxRAMPercentage=70", "-Djava.awt.headless=true", "-jar", "app.jar"]
