# Projet : KHADAMAT
# Fichier : Dockerfile
# Description : Construit et lance le backend Spring Boot (utilise par Render)
# Responsable(s) :
# - BOUSSAK Abdellah
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# Render gratuit = 512 Mo de memoire : on limite le tas Java.
ENV JAVA_TOOL_OPTIONS="-Xmx340m -XX:+UseSerialGC -Duser.timezone=Africa/Casablanca"
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
