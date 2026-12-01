# syntax=docker/dockerfile:1

# ==========================================
# Stage 1: Build (compila el JAR con Maven + JDK 21)
# ==========================================
FROM maven:3.9-eclipse-temurin-21-alpine AS builder

WORKDIR /app

# Copiamos primero el POM para aprovechar la caché de capas de Docker:
# si pom.xml no cambia, las dependencias no se vuelven a descargar.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Copiamos el código fuente y empaquetamos.
# -DskipTests: los tests se ejecutan en CI, no en la imagen de producción.
COPY src ./src
RUN mvn -B -DskipTests clean package

# ==========================================
# Stage 2: Runtime (solo JRE 21, imagen ligera)
# ==========================================
FROM eclipse-temurin:21-jre-alpine AS runtime

# Metadatos de la imagen
LABEL org.opencontainers.image.title="uMarket Backend" \
      org.opencontainers.image.description="API Spring Boot 3 / Java 21 para U-Market" \
      org.opencontainers.image.source="https://github.com/yonkyyyyyy/U-Market"

WORKDIR /app

# curl para healthcheck; usuario no-root para seguridad.
RUN apk add --no-cache curl \
    && addgroup -S appgroup \
    && adduser -S appuser -G appgroup \
    && mkdir -p /app/uploads/staging \
    && chown -R appuser:appgroup /app

# Copiamos únicamente el JAR generado (sin el .original de Spring Boot).
COPY --from=builder /app/target/uMarket-*.jar /app/app.jar
RUN chown appuser:appgroup /app/app.jar

# Seguridad: ejecutar como usuario sin privilegios.
USER appuser

# Puerto configurable por entorno (Spring Boot lee SERVER_PORT).
ENV SERVER_PORT=8080 \
    # Ajustes JVM seguros para contenedores (respeta límites de CPU/RAM del contenedor).
    JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError"

# Variables de entorno esperadas en runtime (NO definir secretos aquí):
#   SPRING_DATASOURCE_URL        -> jdbc:postgresql://<host>:5432/U-Market
#   SPRING_DATASOURCE_USERNAME   -> usuario BD
#   SPRING_DATASOURCE_PASSWORD   -> password BD
#   SPRING_DATA_REDIS_HOST       -> host Redis (preparado para integración)
#   SPRING_DATA_REDIS_PORT       -> puerto Redis (default 6379)
#   SPRING_DATA_REDIS_PASSWORD   -> password Redis (si aplica)
#   RABBITMQ_HOST                -> host RabbitMQ
#   RABBITMQ_PORT                -> puerto RabbitMQ (default 5672)
#   RABBITMQ_USERNAME            -> usuario RabbitMQ
#   RABBITMQ_PASSWORD            -> password RabbitMQ
#   JWT_SECRET                   -> secreto JWT (mín. 32 bytes, seguro)
#   SERVER_PORT                  -> puerto HTTP de la app (default 8080)

EXPOSE 8080

# Healthcheck TCP: no depende de Actuator ni de endpoints públicos.
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD-SHELL nc -z localhost "${SERVER_PORT}" || exit 1

# exec para que Java reciba señales (SIGTERM) y haga shutdown limpio.
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -Dserver.port=${SERVER_PORT} -jar /app/app.jar"]
