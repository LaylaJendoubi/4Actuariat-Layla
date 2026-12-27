FROM eclipse-temurin:17-jre-alpine
# Securite : installe les derniers correctifs du systeme (failles vues par Trivy)
RUN apk upgrade --no-cache
WORKDIR /app
RUN addgroup -S spring && adduser -S spring -G spring
USER spring
COPY target/backend-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
