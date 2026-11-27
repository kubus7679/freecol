# Running a FreeCol Server with Docker

The `docker/` directory contains a container setup for a **stand-alone,
private FreeCol server**. The server runs headless on Java 11, listens on TCP
port `3541`, runs as a non-root user, and stores all mutable data in a Docker
volume at `/data`.

## Contents

| File | Purpose |
| --- | --- |
| `Dockerfile` | Builds the image from `FreeCol.jar`, `data/` and `jars/` |
| `docker-compose.yml` | Starts the server, maps port 3541, manages the volume and a healthcheck |

## Verified configuration

The command-line options used were checked against the source code
(`src/net/sf/freecol/FreeCol.java`,
`src/net/sf/freecol/server/FreeColServer.java`):

- `--server` starts the stand-alone server (`standAloneServer = true`).
- `--private` prevents registration with the meta-server. The server therefore
  does **not** appear in the public game list; clients must connect directly.
- `--server-ip 0.0.0.0` binds to all interfaces inside the container. Without
  this option the server would only listen on loopback and be unreachable from
  outside.
- Port `3541` is the FreeCol default port; it is used consistently in `EXPOSE`,
  the port mapping and the healthcheck.
- `--user-data-directory /data` together with `XDG_CONFIG_HOME`,
  `XDG_DATA_HOME` and `XDG_CACHE_HOME` keeps saves, configuration and logs
  exclusively in the volume:
  - `/data/save` – saved games
  - `/data/config/freecol` – configuration
  - `/data/cache/freecol` – log file
- `--log-console --log-level INFO` writes logs to stdout so that
  `docker compose logs` works.
- `-Djava.awt.headless=true` enables headless mode; `-Xmx2G` limits the heap
  to 2 GiB.
- The healthcheck uses netcat (`nc -z 127.0.0.1 3541`) to check whether the
  port is reachable. `netcat-openbsd` is installed in the image for this
  purpose.

## Requirements

- Docker Engine with the Compose plugin (`docker compose version`)
- For the build: JDK 11 and Ant (see `AGENTS.md`). **Important:** The Dockerfile
  copies an already built `FreeCol.jar` from the project root; the image does
  not compile the source itself. The `jars/` files must be copied as well,
  because the manifest of `FreeCol.jar` references them.

## Quick start

Run from the project root:

```bash
# 1. Build the jar (skip if a current FreeCol.jar already exists)
ant clean package

# 2. Build the image and start the server
docker compose -f docker/docker-compose.yml up -d --build

# 3. Check status and logs
docker compose -f docker/docker-compose.yml ps
docker compose -f docker/docker-compose.yml logs -f
```

The server is then available at `<IP-of-the-Docker-host>:3541`.
After rebuilding `FreeCol.jar`, the image needs to be rebuilt with
`up -d --build`.

## Connecting a client

In the FreeCol client, go to **Multiplayer → Connect directly** and enter the
IP address of the Docker host and port `3541`. Because the server starts with
`--private`, it does **not** show up in the meta-server list. Clients in other
containers must be attached to the same Compose network and can use
`freecol-server` as the hostname.

A quick check from the host:

```bash
nc -z 127.0.0.1 3541 && echo "Server reachable"
```

## Data and persistence

All saved games and settings live in the named volume `freecol-data` (mounted
at `/data`). The volume survives `docker compose down`, `stop` and container
restarts. The exact volume name (the prefix depends on the project name) can
be seen with `docker volume ls | grep freecol-data`.

**Caution:** `docker compose ... down -v` deletes the volume and thus all
saved games. Without `-v`, the data is preserved.

Backup (adjust the volume name if necessary):

```bash
docker run --rm \
  -v docker_freecol-data:/data \
  -v "$PWD":/backup \
  alpine tar -czf /backup/freecol-data.tgz -C /data .
```

## Customizing the configuration

### Different host port

Only change the port mapping in `docker-compose.yml`, e.g. `"4000:3541"`.
The server still listens on `3541` internally; clients then connect via port
`4000`.

### Changing server options or heap size

The arguments are in the `ENTRYPOINT` line of the Dockerfile. Using `command:`
in Compose will not replace them; override `entrypoint` instead. Example as an
additional Compose file `docker/custom.yml`:

```yaml
services:
  freecol-server:
    ports:
      - "4000:4000"
    entrypoint:
      - java
      - -Djava.awt.headless=true
      - -Xmx1G
      - -jar
      - FreeCol.jar
      - --server
      - --private
      - --server-ip
      - 0.0.0.0
      - --server-port
      - "4000"
      - --user-data-directory
      - /data
      - --log-console
      - --log-level
      - FINE
    healthcheck:
      test: ["CMD", "nc", "-z", "127.0.0.1", "4000"]
```

Start it with:

```bash
docker compose -f docker/docker-compose.yml -f docker/custom.yml up -d --build
```

If only the host port changes, the healthcheck above remains correct. If the
**server** port changes, the healthcheck must be adjusted as well.

### Public server

The default configuration is deliberately private. For a public server,
`--private` would have to be removed and `--server-ip` set to an externally
reachable address (not `0.0.0.0`, since that address would be reported to the
meta-server). In addition, outbound connections to `meta.freecol.org:3540` and
inbound connections on port `3541` must be allowed. With NAT/port forwarding,
registration with the meta-server is often problematic; a private server with
a direct IP is usually more reliable.

### Host directory instead of a named volume

A bind mount must match the UID/GID of the `freecol` user inside the container,
otherwise writes will fail. Either chown the directory on the host accordingly
or override the user:

```yaml
services:
  freecol-server:
    volumes:
      - ./server-data:/data
    user: "${UID}:${GID}"
```

The named volume is the simpler and recommended option: on first start Docker
copies the ownership of the image directory into the volume.

## Troubleshooting

| Symptom | Cause / solution |
| --- | --- |
| Build fails at `COPY FreeCol.jar` | `FreeCol.jar` is missing from the project root → run `ant clean package` |
| Container stays `unhealthy` although logs look fine | Old image without `netcat` → rebuild with `up -d --build` |
| `permission denied` in `/data` | Adjust UID/GID for bind mounts, or use the named volume |
| Port not reachable | Check the port mapping, the host firewall and `docker compose logs` |
| Saved games gone after restart | Did you use `down -v`? That deleted the volume |
