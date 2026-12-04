# ---------- Etapa 1: compilación ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
# El pom primero: la descarga de dependencias queda en caché de capas
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# ---------- Etapa 2: ejecución ----------
FROM eclipse-temurin:17-jre-alpine
RUN addgroup -S app && adduser -S -G app app \
 && mkdir -p /data/uploads && chown -R app:app /data
WORKDIR /app
COPY --from=build --chown=app:app /build/target/stepmatch-*.jar /app/app.jar
USER app
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=120s --retries=5 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1
# Forma exec: java es el PID 1 y recibe las señales de parada
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-jar", "/app/app.jar"]