FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /workspace
COPY . .
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre-jammy

WORKDIR /app
RUN groupadd --system --gid 10001 classcore \
    && useradd --system --uid 10001 --gid classcore --home-dir /app classcore \
    && mkdir -p /app/resource \
    && chown -R classcore:classcore /app

COPY --from=build --chown=classcore:classcore \
    /workspace/Class-Core-backend-boot/target/Class-Core-backend-boot-*.jar /app/app.jar

USER classcore
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
