# Construction depuis la racine du projet :
#   docker build -f telemetry-service/Dockerfile -t telemetry-service .

# Étape 1 : compilation (génère aussi le code gRPC à partir du .proto)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY . .
RUN mvn -B -pl telemetry-service -am package -DskipTests

# Étape 2 : image d'exécution, sans les outils de compilation
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system app && mkdir data && chown app data
COPY --from=build /app/telemetry-service/target/telemetry-service-*.jar app.jar
USER app
EXPOSE 9090
ENTRYPOINT ["java", "-jar", "app.jar"]
