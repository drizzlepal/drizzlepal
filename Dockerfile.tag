# ---- build stage ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY settings/settings.xml settings.xml
COPY pom.xml .
COPY commons/ commons/
COPY domains/common/ domains/common/
COPY domains/tag/ domains/tag/
RUN mvnd -e -s settings.xml -f domains/tag/bootstrap/pom.xml -Dmaven.test.skip=true clean package -q

# ---- run stage ----
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /app/domains/tag/bootstrap/target/bootstrap-*.jar app.jar
VOLUME /app/logs
EXPOSE 9020
ENTRYPOINT ["java", "-jar", "app.jar"]
