# Construction depuis la racine du projet :
#   docker build -f orchestrator-service/Dockerfile -t orchestrator-service .

# Étape 1 : compilation (génère aussi le code gRPC à partir du .proto)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY . .
RUN mvn -B -pl orchestrator-service -am package -DskipTests

# Étape 2 : image d'exécution, sans les outils de compilation
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system app && mkdir data && chown app data
COPY --from=build /app/orchestrator-service/target/orchestrator-service-*.jar app.jar
USER app
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "app.jar"]
