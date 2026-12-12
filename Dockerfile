# syntax=docker/dockerfile:1.7
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/root/.m2/repository \
    mvn -B -Dmaven.test.skip=true -pl Class-Core-backend-boot -am package

FROM eclipse-temurin:17-jre-jammy

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl default-mysql-client tzdata \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system app \
    && useradd --system --gid app --home-dir /app app \
    && mkdir -p /app/data/materials /app/data/backups \
    && chown -R app:app /app

WORKDIR /app
COPY --from=build /workspace/Class-Core-backend-boot/target/Class-Core-backend-boot-1.0-SNAPSHOT.jar /app/app.jar

ENV TZ=Asia/Shanghai
ENV JAVA_TOOL_OPTIONS="-Duser.timezone=Asia/Shanghai"

USER app
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
