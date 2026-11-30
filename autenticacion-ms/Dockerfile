# syntax=docker/dockerfile:1
# Imagen de autenticacion-ms. Construir desde esta carpeta:  docker build -t encomiendas/autenticacion-ms .

# ---------- Etapa 1: compilación (JDK completo, no llega a la imagen final) ----------
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /build

# Primero solo el wrapper y el pom: las dependencias quedan en una capa en caché
# y no se vuelven a descargar mientras el pom.xml no cambie.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
# Si la descarga falla por la red, se reintenta; y si vuelve a fallar no se corta el build:
# el paso siguiente (package) descarga lo que falte.
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw \
    && (./mvnw -B -q dependency:go-offline || ./mvnw -B -q dependency:go-offline || true)

# Luego el código fuente. Las pruebas se ejecutan en el pipeline de CI, no aquí.
COPY src/ src/
RUN ./mvnw -B -q package -DskipTests \
    && cp target/*.jar application.jar \
    && java -Djarmode=tools -jar application.jar extract --layers --destination extracted \
    && mkdir -p extracted/dependencies extracted/spring-boot-loader extracted/snapshot-dependencies extracted/application

# ---------- Etapa 2: ejecución (solo JRE sobre Alpine) ----------
FROM eclipse-temurin:25-jre-alpine

# Usuario sin privilegios: el proceso no corre como root.
RUN addgroup -S spring && adduser -S spring -G spring
WORKDIR /app

# Capas ordenadas de la que menos cambia a la que más cambia (mejor uso de caché al publicar).
COPY --from=build /build/extracted/dependencies/ ./
COPY --from=build /build/extracted/spring-boot-loader/ ./
COPY --from=build /build/extracted/snapshot-dependencies/ ./
COPY --from=build /build/extracted/application/ ./

USER spring
EXPOSE 8083

# La JVM usa hasta el 75 % de la memoria asignada al contenedor.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError"

HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=3 \
    CMD wget -qO- http://127.0.0.1:8083/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar application.jar"]
