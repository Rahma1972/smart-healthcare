# Construction depuis la racine du projet :
#   docker build -f gateway/Dockerfile -t gateway .

# Étape 1 : compilation
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY . .
RUN mvn -B -pl gateway -am package -DskipTests

# Étape 2 : image d'exécution, sans les outils de compilation
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system app
COPY --from=build /app/gateway/target/gateway-*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
