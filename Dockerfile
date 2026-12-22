# Build the jar first: ./gradlew bootJar && docker build -t sky-project .

# Builder stage: extract the boot jar into Spring Boot layers.
FROM eclipse-temurin:21.0.13.1_2-jre@sha256:29a28010cbba870b62ada5c495c258393aef8476c9ba886059de4901024bbd6b AS builder
WORKDIR /builder
COPY build/libs/application.jar application.jar
RUN java -Djarmode=tools -jar application.jar extract --layers --destination extracted

# Runtime stage. Keep the image reference the same as in the builder stage.
FROM eclipse-temurin:21.0.13.1_2-jre@sha256:29a28010cbba870b62ada5c495c258393aef8476c9ba886059de4901024bbd6b

LABEL org.opencontainers.image.title="sky-project" \
      org.opencontainers.image.source="https://github.com/pereira-a/sky-project" \
      org.opencontainers.image.licenses="LicenseRef-Proprietary"

RUN groupadd --gid 10001 sky \
    && useradd --uid 10001 --gid sky --no-create-home --home-dir /application --shell /usr/sbin/nologin sky

WORKDIR /application

# Default only. Override it at run time with -e JAVA_TOOL_OPTIONS=...
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
    CMD wget -q --tries=1 -O /dev/null http://localhost:8080/actuator/health || exit 1

# One image layer per Spring Boot layer. A code change rebuilds only the last one.
COPY --from=builder --chown=10001:10001 /builder/extracted/dependencies/ ./
COPY --from=builder --chown=10001:10001 /builder/extracted/spring-boot-loader/ ./
COPY --from=builder --chown=10001:10001 /builder/extracted/snapshot-dependencies/ ./
COPY --from=builder --chown=10001:10001 /builder/extracted/application/ ./

USER 10001:10001

# Exec form: the JVM is PID 1 and receives SIGTERM directly.
ENTRYPOINT ["java", "-jar", "application.jar"]
