# Dockerfile za backend (Spring Boot). Frontend ide posebno (Vercel), pa ovde
# nije uključen.
#
# Dve faze ("multi-stage build"):
#   1. build: puna Java (JDK) i Maven sklapaju JAR.
#   2. runtime: samo Java za pokretanje (JRE) i taj jedan JAR.
# Konačna slika nema Maven, izvorni kod ni testove, pa je manja i ima manje
# stvari koje mogu da imaju bezbednosne rupe.

# ---------- 1. faza: build ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Prvo samo fajlovi koji opisuju zavisnosti. Docker kešira svaki korak
# ("sloj"): dok se pom.xml ne promeni, sledeći RUN se ne ponavlja i
# zavisnosti se ne skidaju iznova pri svakoj izmeni koda.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

# Tek sad izvorni kod. Testovi se ovde preskaču jer ih već pušta CI
# (i trebao bi im Docker unutar Dockera za Testcontainers).
COPY src src
RUN ./mvnw -B -q package -DskipTests && cp target/*.jar app.jar

# ---------- 2. faza: runtime ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

# Aplikacija ne radi kao root. Ako neko nađe rupu u aplikaciji, dobija
# prava ovog korisnika, a ne celog kontejnera.
RUN useradd --system --uid 10001 glumac
USER glumac

COPY --from=build /app/app.jar app.jar

# U kontejneru uvek prod profil. Tajne (DB_URL, DB_USERNAME, DB_PASSWORD,
# JWT_SECRET, APP_CORS_ALLOWED_ORIGIN_PATTERNS) NE idu ovde, nego u
# promenljive okruženja na hostingu.
ENV SPRING_PROFILES_ACTIVE=prod
# Java vidi ograničenje memorije kontejnera; 75% ostavlja mesta za ostalo.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"

# Samo dokumentacija: na kom portu aplikacija sluša. Stvarni port se bira
# promenljivom PORT (vidi server.port u application-prod.properties).
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
