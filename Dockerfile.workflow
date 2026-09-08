# Build context: domains/workflow/bootstrap. Prebuilt jar produced by mvnd package.
FROM bellsoft/liberica-openjdk-debian:17.0.16-cds
RUN apt-get update && apt-get upgrade -y --no-install-recommends && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY target/bootstrap-*.jar app.jar
VOLUME /app/logs
EXPOSE 9060
ENTRYPOINT ["java", "-jar", "app.jar"]