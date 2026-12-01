FROM eclipse-temurin:17-jdk
WORKDIR /app
COPY . .
RUN chmod +x build.sh run-api.sh && ./build.sh
EXPOSE 8080
CMD ["sh", "-c", "./run-api.sh ${PORT:-8080}"]
