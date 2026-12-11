# Construction depuis la racine du projet :
#   docker build -f portal-service/Dockerfile -t portal-service .

# Étape 1 : compilation
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY . .
RUN mvn -B -pl portal-service -am package -DskipTests

# Étape 2 : image d'exécution, sans les outils de compilation
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system app && mkdir data && chown app data
COPY --from=build /app/portal-service/target/portal-service-*.jar app.jar
USER app
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
