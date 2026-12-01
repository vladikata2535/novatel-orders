FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml ./
COPY common-events/pom.xml common-events/
COPY order-service/pom.xml order-service/
COPY billing-service/pom.xml billing-service/
COPY provisioning-service/pom.xml provisioning-service/
COPY notification-service/pom.xml notification-service/
COPY api-gateway/pom.xml api-gateway/
COPY common-events/src common-events/src
COPY notification-service/src notification-service/src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -pl notification-service -am package -DskipTests
RUN java -Djarmode=tools -jar notification-service/target/notification-service-*.jar extract --layers --launcher --destination extracted

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./
USER app
EXPOSE 8084
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "org.springframework.boot.loader.launch.JarLauncher"]
