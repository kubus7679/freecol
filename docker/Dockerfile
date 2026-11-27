FROM eclipse-temurin:11-jre

# netcat is needed for the healthcheck in docker-compose.yml
RUN apt-get update \
 && apt-get install -y --no-install-recommends netcat-openbsd \
 && rm -rf /var/lib/apt/lists/*

RUN groupadd -r freecol && useradd -r -g freecol freecol

WORKDIR /freecol

COPY FreeCol.jar .
COPY data/ data/
COPY jars/ jars/

ENV XDG_CONFIG_HOME=/data/config
ENV XDG_DATA_HOME=/data/share
ENV XDG_CACHE_HOME=/data/cache

RUN mkdir -p /data/config /data/share /data/cache && \
    chown -R freecol:freecol /data

USER freecol

EXPOSE 3541

VOLUME ["/data"]

ENTRYPOINT ["java", \
  "-Djava.awt.headless=true", \
  "-Xmx2G", \
  "-jar", "FreeCol.jar", \
  "--server", "--private", \
  "--server-ip", "0.0.0.0", \
  "--user-data-directory", "/data", \
  "--log-console", "--log-level", "INFO"]
