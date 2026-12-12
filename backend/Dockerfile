# Stage 1: Build Spring Boot JAR using Maven and JDK 17
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# Stage 2: Minimal JRE 17 runtime image
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S voiceguard && adduser -S voiceguard -G voiceguard
COPY --from=build /app/target/voiceguard-backend-*.jar app.jar
RUN chown voiceguard:voiceguard app.jar

USER voiceguard
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
