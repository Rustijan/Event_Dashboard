# syntax=docker/dockerfile:1

# ---- Stage 1: build the jar ----------------------------------------------
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# Copy the build files first: dependencies are downloaded once and cached
# until pom.xml changes, so editing Java code does not re-download them.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw \
    && ./mvnw -q -B dependency:go-offline

COPY src src
# Tests run in CI and locally; the image build only packages.
RUN ./mvnw -q -B package -DskipTests \
    && java -Djarmode=tools -jar target/*.jar extract --layers --launcher --destination extracted

# ---- Stage 2: small runtime image ----------------------------------------
FROM eclipse-temurin:25-jre
WORKDIR /app

# Run as an unprivileged user, never as root.
RUN groupadd --system eventhub && useradd --system --gid eventhub eventhub \
    && mkdir -p /app/logs && chown eventhub:eventhub /app/logs

# One layer per kind of content: dependencies rarely change, the application
# layer changes on every build, so pushes and pulls stay small.
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

USER eventhub
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
# Templates never change inside the image, so cache them.
ENV SPRING_THYMELEAF_CACHE=true
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
