# ---- build: compile the Spring Boot jar ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
# cache dependencies in their own layer so code-only changes rebuild fast
RUN mvn -B -q dependency:go-offline || true
COPY src ./src
RUN mvn -B -q -DskipTests package && cp target/*.jar /src/app.jar

# ---- run: small JRE image, non-root user ----
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 1001 app && chown app /app   # some services write under ./target/tomcat
COPY --from=build /src/app.jar app.jar
USER app
EXPOSE 9090
# heap sized from the container's memory limit (see docker-compose.yml)
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Xss512k"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
