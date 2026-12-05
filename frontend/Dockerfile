FROM eclipse-temurin:21-jdk
WORKDIR /app

COPY DevServer.java .
COPY public ./public

CMD ["java", "-Dbackend=http://backend:8080", "DevServer.java"]