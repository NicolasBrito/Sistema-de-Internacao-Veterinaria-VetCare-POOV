# syntax=docker/dockerfile:1
FROM eclipse-temurin:17-jdk
WORKDIR /app

# Versão explícita do driver para tornar a construção previsível.
ARG JDBC_VERSION=42.7.15
ADD --chmod=0644 https://repo.maven.apache.org/maven2/org/postgresql/postgresql/${JDBC_VERSION}/postgresql-${JDBC_VERSION}.jar /app/lib/postgresql-${JDBC_VERSION}.jar

COPY src/ src/
COPY testes/*.java testes/
COPY compilar.sh .
RUN sh compilar.sh \
    && mkdir -p build/testes \
    && javac --release 17 -encoding UTF-8 -cp VetCare.jar -d build/testes testes/*.java \
    && java -cp VetCare.jar:build/testes TesteModelo

# CMD pode ser substituído por comandos de teste com docker compose run.
CMD ["java", "-Dfile.encoding=UTF-8", "-Duser.timezone=America/Sao_Paulo", "-cp", "VetCare.jar:lib/*", "vetcare.Main"]
