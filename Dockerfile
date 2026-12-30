FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
RUN ./gradlew dependencies --configuration runtimeClasspath --console=plain
COPY src src
RUN ./gradlew bootJar --console=plain

FROM eclipse-temurin:21-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends sqlite3 \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 10001 pingsaju \
    && install -d -o pingsaju /data
WORKDIR /app
COPY --from=build /app/build/libs/pingsaju-server-0.0.1.jar app.jar
COPY --chmod=755 scripts/backup-shares.sh /usr/local/bin/backup-shares
ENV SHARE_DB_PATH=/data/shares.db
USER pingsaju
VOLUME /data
EXPOSE 4000
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
