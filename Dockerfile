FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q -DskipTests package && mkdir -p /out && cp target/*.jar /out/gamms.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /out/gamms.jar /app/gamms.jar
EXPOSE 8080
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/gamms.jar"]
