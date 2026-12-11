# Construction depuis la racine du projet :
#   docker build -f sensor-simulator/Dockerfile -t sensor-simulator .

# Étape 1 : compilation (génère aussi le code gRPC à partir du .proto)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY . .
RUN mvn -B -pl sensor-simulator -am package -DskipTests

# Étape 2 : image d'exécution, sans les outils de compilation
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system app
COPY --from=build /app/sensor-simulator/target/sensor-simulator-*.jar app.jar
USER app
ENTRYPOINT ["java", "-jar", "app.jar"]
