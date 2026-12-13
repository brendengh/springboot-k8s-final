# Runtime image for the webapp. deploy.sh builds the JAR first, then runs
# "minikube image build -t helloworld:1 ." so the image is available inside Minikube.
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/helloworld-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
