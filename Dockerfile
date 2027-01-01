FROM eclipse-temurin:21.0.13.1_2-jre-noble
WORKDIR /app
COPY build/libs/kunglog.jar /app/kunglog.jar
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/kunglog.jar"]
