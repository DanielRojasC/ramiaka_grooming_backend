# Multi-arch (linux/amd64 Contabo/Hostinger/KVM; linux/arm64 OCI Ampere A1).
# Build: docker build -t ramiaka-api:latest .
# Compose (preferred VPS): deploy/compose.vps.yml — docs/deploy/vps-docker.md
# OCI host Postgres: docs/deploy/oci-always-free.md (often --network host).

FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY . .
RUN chmod +x mvnw \
	&& ./mvnw -q -B -DskipTests package \
	&& java -Djarmode=tools -jar target/ramiaka-grooming-backend-*.jar extract \
		--layers --launcher --destination extracted

FROM eclipse-temurin:25-jre
# /app/uploads must exist and belong to ramiaka before the named volume mounts there;
# otherwise Docker creates it as root and photo uploads fail with AccessDeniedException.
RUN useradd --system --uid 10001 --home-dir /app --shell /usr/sbin/nologin ramiaka \
	&& mkdir -p /app/uploads \
	&& chown ramiaka:ramiaka /app/uploads
USER ramiaka
WORKDIR /app
COPY --from=build /app/extracted/dependencies/ ./
COPY --from=build /app/extracted/spring-boot-loader/ ./
COPY --from=build /app/extracted/snapshot-dependencies/ ./
COPY --from=build /app/extracted/application/ ./
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "org.springframework.boot.loader.launch.JarLauncher"]
