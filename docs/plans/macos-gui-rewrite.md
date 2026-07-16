# macOS GUI Rewrite: Plan

## Goal
Replace the Swing GUI (~344 files, ~72k lines) with a native SwiftUI client while keeping the Java backend (server, AI, game model, network protocol) completely untouched.

## Strategy

| Layer | Technology | Change |
|---|---|---|
| Frontend | SwiftUI / AppKit | New implementation, replaces Swing |
| Backend | Java (existing) | Unchanged. Compiled at `--release 11`, runs on JDK 11+ |
| Communication | TCP/XML (existing protocol, port 3541) | Unchanged |
| Server hosting | Docker (headless JRE) | New — provides lifecycle & isolation |

## Architecture

```
┌─────────────────────────────────────────────┐
│                SwiftUI Client                │
│  (SPM, macOS 14+, separates Repo)            │
│                                              │
│  Targets: FreeColProtocol → FreeColGame      │
│           → FreeColClient → FreeColUI        │
│                                              │
│  Server manuell via docker compose gestartet  │
└─────────────────────┬───────────────────────┘
                      │ TCP port 3541
┌─────────────────────▼───────────────────────┐
│        Docker Container (headless)           │
│  Image: eclipse-temurin:11-jre (Ubuntu LTS) │
│  Running: java -jar FreeCol.jar --server     │
│  Volume: ~/Library/Application Support/...   │
│  Restart: unless-stopped                     │
│                                              │
│  XDG paths inside container:                 │
│    XDG_CONFIG_HOME=/data/config              │
│    XDG_DATA_HOME=/data/share                 │
│    XDG_CACHE_HOME=/data/cache                │
└─────────────────────────────────────────────┘
```

## Repository-Struktur

**FreeCol** (dieses Repo) — Java-Backend, unverändert.

**FreeColClient** (separates Repo):
```
FreeColClient/
  Package.swift
  docker/
    docker-compose.yml        # Referenz (manueller Start)
  Tools/
    codegen.py                # Python: Java → Swift Code-Generator
  Sources/
    FreeColProtocol/           # Phase 2
      FreeColProtocol.docc/
      Messages/               # ~70 Swift-Typen (code-generiert)
      XML/                    # XMLDecoder.swift, XMLEncoder.swift
      Connection.swift        # actor, NWConnection
      QuestionAnswer.swift    # Question/Reply
      Handshake.swift         # Login-Sequenz
    FreeColGame/              # Phase 3
    FreeColClient/            # Phase 3
    FreeColUI/                # Phase 4
  Tests/
    FreeColProtocolTests/
    FreeColGameTests/
  Docs/
    protocol.md               # Protokoll-Referenz
```

## Architekturentscheidungen

| Aspekt | Entscheidung |
|---|---|
| Swift-Projekt | Separate Git-Repo |
| Build-System | Swift Package Manager |
| macOS Minimum | 14 Sonoma |
| XML-Parsing | Foundation XMLParser (keine Dependencies) |
| Message-Umfang | Alle ~70 Typen via Code-Generator |
| Code-Generator | Python (`Tools/codegen.py` im Client-Repo) |
| Connection API | async/await + actor |
| Server-Management | Manuell (docker-compose.yml beigelegt) |
| CI | Später |

## Milestones

### Phase 1: Infrastructure (DONE)
- [x] JDK 11–26 Kompatibilität (`FreeCol.java`, `build.xml`)
- [x] Dockerfile & docker-compose.yml
- [x] Autosave, Shutdown-Save, End-Game-Exit

### Phase 2: Protocol Bridge
- [ ] 2a: Protokoll dokumentieren (`Docs/protocol.md`)
- [ ] 2b: Code-Generator (`Tools/codegen.py`)
- [ ] 2c: XML Layer (XMLDecoder, XMLEncoder)
- [ ] 2d: TCP Connection (actor, NWConnection)
- [ ] 2e: Question/Reply Mechanismus
- [ ] 2f: Handshake/Login
- [ ] 2g: Tests

### Phase 3: Game Model & Client
- [ ] Swift-Typen für Game Model (Game, Player, Tile, Unit, Colony, Map, Specification)
- [ ] GameStateManager (verarbeitet update/partial/remove)
- [ ] TurnHandler (setCurrentPlayer, newTurn)
- [ ] High-Level Client API

### Phase 4: SwiftUI App
- [ ] Main Menu, Map View, City View, Unit Interaction
- [ ] Europe, Trade, Diplomacy
- [ ] Lokalisierung

### Phase 5: Polish
- [ ] Auto-Update, Signing, App Store

## Protocol Wire Format (Referenz)

| Aspect | Detail |
|---|---|
| Transport | Plain TCP (kein TLS) |
| Port | 3541 |
| Encoding | UTF-8 |
| Serialization | StAX-artig (Java XMLStreamWriter/Reader) |
| Framing | Newline-delimited (`\n`, `0x0A`), eine XML-Zeile pro Message |
| Kein Length Prefix | BufferedReader.readLine() bis `\n` |
| Kein XML-Declaration | Nur nackte XML-Elemente |
| Trivial Message | `<tag/>\n` |
| Complex Message | `<tag attr="val"><child/></tag>\n` |
| Multi-Message | `<multiple><update>...</update><remove>...</remove></multiple>\n` |
| Question/Reply | `<question networkReplyId="N"><move .../></question>\n` → `<reply networkReplyId="N"><update>...</update></reply>\n` |

## Docker Build & Run

```bash
docker compose -f docker/docker-compose.yml build
docker compose -f docker/docker-compose.yml up -d
docker compose -f docker/docker-compose.yml logs -f
docker compose -f docker/docker-compose.yml down
```

## Constraints & Notes

- Java bytecode target: `--release 11`, läuft auf JDK 25+
- Kein Maven/Gradle; Ant + jars/
- Docker: `eclipse-temurin:11-jre` (Ubuntu, multi-arch)
- Data directory: Docker-Volume mit XDG-Umgebungsvariablen
