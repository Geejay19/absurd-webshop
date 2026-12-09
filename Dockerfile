# Base image that laready contain Java 21
FROM amazoncorretto:21

# Which module to package: gateway, product service or main service
ARG SERVICE

# Copy that module's built jar into the image
COPY ${SERVICE}/build/libs/*.jar /app.jar

# The command that runs when a container starts
ENTRYPOINT ["java","-jar", "/app.jar"]
