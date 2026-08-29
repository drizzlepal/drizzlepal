# Build context: domains/tag/bootstrap. Prebuilt jar produced by:
#   mvn -f pom.xml package   ->  domains/tag/bootstrap/target/bootstrap-*.jar
FROM bellsoft/liberica-openjdk-debian:17.0.16-cds
WORKDIR /app
COPY target/bootstrap-*.jar app.jar
VOLUME /app/logs
EXPOSE 9020
ENTRYPOINT ["java", "-jar", "app.jar"]
