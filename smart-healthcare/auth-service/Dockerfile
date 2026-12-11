# Construction depuis la racine du projet :
#   docker build -f auth-service/Dockerfile -t auth-service .

# Étape 1 : compilation
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY . .
RUN mvn -B -pl auth-service -am package -DskipTests

# Étape 2 : image d'exécution, sans les outils de compilation
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system app && mkdir data && chown app data
COPY --from=build /app/auth-service/target/auth-service-*.jar app.jar
USER app
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
