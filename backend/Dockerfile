ARG JAR_SOURCE=build
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY backend/ backend/
RUN mvn -B -ntp -DskipTests package

# CI downloads only the JARs produced by the Maven verification job.
FROM scratch AS verified
COPY verified/ /workspace/backend/

FROM ${JAR_SOURCE} AS artifacts

FROM eclipse-temurin:21-jre-jammy
ARG SERVICE
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd -r portal && useradd -r -g portal portal
WORKDIR /app
COPY --from=artifacts /workspace/backend/${SERVICE}/target/${SERVICE}-*.jar /app/app.jar
USER portal
ENTRYPOINT ["java","-jar","/app/app.jar"]
