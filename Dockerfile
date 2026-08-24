# ---------- Stage 1: Build ----------
# Uses a full Maven+JDK image just to compile & package. This image is thrown away
# after the build - it never ships, which is why the final image stays small.
FROM maven:3.9-eclipse-temurin-25 AS build

WORKDIR /app

# Copy pom.xml first and download dependencies separately.
# Docker caches this layer, so re-builds after only a code change skip re-downloading
# the entire Maven dependency tree - the main reason multi-stage/layered Docker builds
# are faster for CI/CD than a single naive "COPY . . && mvn package" image.
COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# ---------- Stage 2: Runtime ----------
# Slim JRE-only image (no Maven, no JDK, no build tools) - this is what actually
# gets pushed to ECR and run on EC2. Much smaller attack surface & pull time.
FROM eclipse-temurin:25-jre-jammy

WORKDIR /app

# Run as a non-root user - basic container security hygiene, worth mentioning in interviews
RUN addgroup --system spring && adduser --system --ingroup spring spring
USER spring:spring

COPY --from=build /app/target/expense-tracker-api.jar app.jar

EXPOSE 8080

# Spring profile defaults to prod inside containers; override at `docker run` time if needed
ENV SPRING_PROFILES_ACTIVE=prod

# Basic container-level health check - Docker/ECS can use this to know if the app is alive
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
