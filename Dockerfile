# syntax=docker/dockerfile:1
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre-jammy
RUN command -v wget >/dev/null || (apt-get update && apt-get install -y --no-install-recommends wget && rm -rf /var/lib/apt/lists/*)
WORKDIR /opt/bank
COPY --from=build /src/discovery-service/target/*.jar discovery-service.jar
COPY --from=build /src/config-service/target/*.jar config-service.jar
COPY --from=build /src/gateway-service/target/*.jar gateway-service.jar
COPY --from=build /src/beneficiary-service/target/*.jar beneficiary-service.jar
COPY --from=build /src/transfer-service/target/*.jar transfer-service.jar
COPY --from=build /src/chat-bot-service/target/*.jar chat-bot-service.jar
RUN mkdir -p /var/lib/bank && chown 10001:10001 /var/lib/bank
USER 10001:10001
ENTRYPOINT ["java", "-jar"]
CMD ["gateway-service.jar"]
