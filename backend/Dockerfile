# Le jar est deja construit et teste par Maven : on livre exactement ce fichier
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Securite : l'application ne tourne pas en root
RUN addgroup -S spring && adduser -S spring -G spring
USER spring

COPY target/backend-1.0.0.jar app.jar
EXPOSE 8080

# Java utilise au maximum 75 % de la memoire du conteneur
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
