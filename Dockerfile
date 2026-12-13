FROM eclipse-temurin:17-jdk AS build

WORKDIR /workspace

COPY . .

RUN chmod +x mvnw && \
    ./mvnw -B -pl cli -am clean verify

FROM eclipse-temurin:17-jdk

WORKDIR /opt/codemetrics

COPY --from=build \
    /workspace/cli/target/cli-1.0-SNAPSHOT-standalone.jar \
    cli.jar

ENTRYPOINT ["java", "-jar", "/opt/codemetrics/cli.jar"]
