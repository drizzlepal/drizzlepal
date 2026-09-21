# Build context: domains/tag/bootstrap. Prebuilt jar produced by:
#   mvn -f pom.xml package   ->  domains/tag/bootstrap/target/bootstrap-*.jar
FROM bellsoft/liberica-openjdk-debian:17.0.16-cds
RUN apt-get update && apt-get upgrade -y --no-install-recommends && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY target/drizzlepal-domains-tag-bootstrap-*.jar app.jar
COPY target/jars/ jars/
VOLUME /app/logs
EXPOSE 9020
ENTRYPOINT ["java", "-jar", "app.jar"]
