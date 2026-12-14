FROM eclipse-temurin:17-jre-jammy

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl default-mysql-client tzdata \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system app \
    && useradd --system --gid app --home-dir /app app \
    && mkdir -p /app/data/materials /app/data/backups \
    && chown -R app:app /app

WORKDIR /app
COPY Class-Core-backend-boot/target/*.jar /app/app.jar

ENV TZ=Asia/Shanghai
ENV JAVA_TOOL_OPTIONS="-Duser.timezone=Asia/Shanghai"

USER app
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
