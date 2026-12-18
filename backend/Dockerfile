FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY backend/ backend/
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre-jammy
ARG SERVICE
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd -r portal && useradd -r -g portal portal
WORKDIR /app
COPY --from=build /workspace/backend/${SERVICE}/target/${SERVICE}-0.1.0-SNAPSHOT.jar /app/app.jar
USER portal
ENTRYPOINT ["java","-jar","/app/app.jar"]
