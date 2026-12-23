
# Build the application using Java 21
FROM eclipse-temurin:21-jdk-noble AS build

WORKDIR /build

COPY .mvn .mvn
COPY mvnw pom.xml ./

RUN chmod +x mvnw

COPY src src

RUN ./mvnw --batch-mode --no-transfer-progress -DskipTests package

# Run only the packaged application
FROM eclipse-temurin:21-jre-noble

WORKDIR /app

COPY --from=build /build/target/*.jar app.jar

EXPOSE 8080

USER 10001

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
