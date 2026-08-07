FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /app

COPY pom.xml ./
COPY src ./src

RUN mvn -q clean package

FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build /app/target/java-load-balancer-1.0.0.jar /app/java-load-balancer.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/java-load-balancer.jar"]