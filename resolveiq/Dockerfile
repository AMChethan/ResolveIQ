# Multi-stage production Dockerfile for ResolveIQ Backend
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .
RUN mvn -B dependency:go-offline

COPY src src
RUN mvn -B package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S resolveiq && adduser -S resolveiq -G resolveiq
COPY --from=build /app/target/*.jar app.jar
RUN chown resolveiq:resolveiq app.jar

USER resolveiq
EXPOSE 8080

ENTRYPOINT ["java", "-Dspring.profiles.active=prod", "-jar", "app.jar"]
