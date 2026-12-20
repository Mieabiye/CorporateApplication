# Stage 1: Build the application
FROM gradle:9.3.0-jdk17 AS build

WORKDIR /home/gradle/app

COPY --chown=gradle:gradle . .

RUN gradle --no-daemon clean shadowJar

# Stage 2: Run the application
FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build /home/gradle/app/build/libs/*-all.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]