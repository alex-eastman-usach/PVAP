# Etapa 1: compilar el JAR con Gradle
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
# Corrige posibles saltos de línea de Windows (CRLF) y da permiso de ejecución
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew

COPY src ./src
RUN ./gradlew bootJar -x test --no-daemon

# Etapa 2: imagen de ejecución (sin Alpine para evitar problemas con fuentes/PDF)
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
