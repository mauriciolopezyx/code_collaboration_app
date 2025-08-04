FROM amazoncorretto:21-alpine-jdk
LABEL maintainer="Mauricio Lopez mauriciolopezyx@gmail.com"
COPY target/backend-0.0.1-SNAPSHOT.jar app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]